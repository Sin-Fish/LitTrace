package com.aireader.paper;

import com.aireader.core.api.PageResponse;
import com.aireader.core.exception.BusinessException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 论文读操作服务。
 */
@Service
public class PaperQueryService {

    private final PaperRepository paperRepository;
    private final PaperReferenceRepository paperReferenceRepository;
    private final PaperRelationRepository paperRelationRepository;
    private final ParseTaskRepository parseTaskRepository;

    public PaperQueryService(
            PaperRepository paperRepository,
            PaperReferenceRepository paperReferenceRepository,
            PaperRelationRepository paperRelationRepository,
            ParseTaskRepository parseTaskRepository
    ) {
        this.paperRepository = paperRepository;
        this.paperReferenceRepository = paperReferenceRepository;
        this.paperRelationRepository = paperRelationRepository;
        this.parseTaskRepository = parseTaskRepository;
    }

    /**
     * 分页查询论文列表。
     *
     * @param keyword 搜索关键词
     * @param year 年份筛选
     * @param page 页号
     * @param size 页大小
     * @return 分页结果
     */
    public PageResponse<PaperItemResponse> listPapers(String keyword, Integer year, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(paperRepository.findAll(buildPaperSpecification(keyword, year), pageRequest).map(PaperMapper::toItem));
    }

    /**
     * 获取论文详情。
     *
     * @param paperId 论文主键
     * @return 详情结构
     */
    @Transactional(readOnly = true)
    public PaperDetailResponse getPaperDetail(Long paperId) {
        Paper paper = loadPaper(paperId);
        List<PaperReference> references = paperReferenceRepository.findByPaperIdOrderByIdAsc(paperId);
        Map<Long, String> matchedTitles = buildMatchedTitleMap(references);
        long outboundCount = paperRelationRepository.countBySourcePaperId(paperId);
        long inboundCount = paperRelationRepository.countByTargetPaperId(paperId);
        ParseTask latestTask = parseTaskRepository.findTopByPaperIdOrderByCreatedAtDesc(paperId).orElse(null);
        return PaperMapper.toDetail(
                paper,
                references.stream().map(reference -> PaperMapper.toReference(reference, matchedTitles)).toList(),
                outboundCount,
                inboundCount,
                latestTask
        );
    }

    /**
     * 获取单篇论文的引用图谱。
     *
     * @param paperId 论文主键
     * @return 图谱响应
     */
    @Transactional(readOnly = true)
    public PaperGraphResponse getPaperGraph(Long paperId) {
        Paper centerPaper = loadPaper(paperId);
        List<PaperRelation> relations = paperRelationRepository.findBySourcePaperIdOrTargetPaperId(paperId, paperId);
        Map<Long, Paper> paperMap = new HashMap<>();
        paperMap.put(centerPaper.getId(), centerPaper);
        for (PaperRelation relation : relations) {
            paperMap.put(relation.getSourcePaper().getId(), relation.getSourcePaper());
            paperMap.put(relation.getTargetPaper().getId(), relation.getTargetPaper());
        }

        List<PaperGraphResponse.Node> nodes = paperMap.values().stream()
                .map(paper -> new PaperGraphResponse.Node(
                        paper.getId(),
                        paper.getTitle(),
                        paper.getPublicationYear(),
                        paper.getId().equals(centerPaper.getId())
                ))
                .sorted(Comparator
                        .comparing(PaperGraphResponse.Node::highlighted).reversed()
                        .thenComparing(node -> node.title().toLowerCase()))
                .toList();

        List<PaperGraphResponse.Edge> edges = relations.stream()
                .map(relation -> new PaperGraphResponse.Edge(
                        relation.getSourcePaper().getId(),
                        relation.getTargetPaper().getId(),
                        relation.getRelationType(),
                        relation.getConfidence()
                ))
                .toList();

        return new PaperGraphResponse(centerPaper.getId(), nodes, edges);
    }

    /**
     * 分页读取任务列表。
     *
     * @param page 页号
     * @param size 页大小
     * @return 任务分页
     */
    @Transactional(readOnly = true)
    public PageResponse<ParseTaskResponse> listTasks(int page, int size) {
        List<ParseTask> sortedTasks = parseTaskRepository.findAll().stream()
                .sorted(taskComparator())
                .toList();
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        int fromIndex = Math.min(safePage * safeSize, sortedTasks.size());
        int toIndex = Math.min(fromIndex + safeSize, sortedTasks.size());
        PageImpl<ParseTask> taskPage = new PageImpl<>(
                sortedTasks.subList(fromIndex, toIndex),
                PageRequest.of(safePage, safeSize),
                sortedTasks.size()
        );
        return PageResponse.from(taskPage.map(PaperMapper::toTask));
    }

    /**
     * Load the original PDF descriptor for preview.
     *
     * @param paperId paper id
     * @return file descriptor
     */
    @Transactional(readOnly = true)
    public PaperFileDescriptor getPaperFile(Long paperId) {
        Paper paper = loadPaper(paperId);
        Path filePath = Path.of(paper.getFilePath()).normalize().toAbsolutePath();
        if (!Files.exists(filePath)) {
            throw new BusinessException("未找到对应原文文件");
        }
        return new PaperFileDescriptor(paper.getOriginalFileName(), filePath);
    }

    /**
     * 按条件构造论文查询规格。
     *
     * @param keyword 关键词
     * @param year 年份
     * @return 查询规格
     */
    private Specification<Paper> buildPaperSpecification(String keyword, Integer year) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new java.util.ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String likeKeyword = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), likeKeyword),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("authors")), likeKeyword),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("venue")), likeKeyword),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("keywords")), likeKeyword),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("originalFileName")), likeKeyword)
                ));
            }
            if (year != null) {
                predicates.add(criteriaBuilder.equal(root.get("publicationYear"), year));
            }
            return predicates.isEmpty()
                    ? criteriaBuilder.conjunction()
                    : criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    /**
     * 根据参考文献构造匹配标题表。
     *
     * @param references 参考文献列表
     * @return 匹配标题表
     */
    private Map<Long, String> buildMatchedTitleMap(List<PaperReference> references) {
        List<Long> matchedIds = references.stream()
                .map(PaperReference::getMatchedPaperId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> matchedTitles = new HashMap<>();
        paperRepository.findAllById(matchedIds)
                .forEach(paper -> matchedTitles.put(paper.getId(), paper.getTitle()));
        return matchedTitles;
    }

    /**
     * 读取论文并在不存在时抛错。
     *
     * @param paperId 论文主键
     * @return 论文实体
     */
    private Paper loadPaper(Long paperId) {
        return paperRepository.findById(paperId)
                .orElseThrow(() -> new BusinessException("未找到对应论文"));
    }

    private Comparator<ParseTask> taskComparator() {
        return Comparator
                .comparingInt(this::taskStatusPriority)
                .thenComparing(task -> isQueueManaged(task) ? task.getQueueOrder() : Long.MAX_VALUE)
                .thenComparing(ParseTask::getUpdatedAt, Comparator.reverseOrder())
                .thenComparing(ParseTask::getCreatedAt, Comparator.reverseOrder());
    }

    private int taskStatusPriority(ParseTask task) {
        return switch (task.getStatus()) {
            case PROCESSING -> 0;
            case PENDING -> 1;
            case PAUSED -> 2;
            case FAILED -> 3;
            case SUCCESS -> 4;
        };
    }

    private boolean isQueueManaged(ParseTask task) {
        return task.getStatus() == TaskStatus.PENDING || task.getStatus() == TaskStatus.PAUSED;
    }
}
