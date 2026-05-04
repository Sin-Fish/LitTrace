package com.aireader.paper;

import com.aireader.core.api.PageResponse;
import com.aireader.core.exception.BusinessException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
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
     * @param keyword 检索关键词
     * @param year 年份筛选
     * @param page 页号
     * @param size 页大小
     * @return 分页结果
     */
    public PageResponse<PaperItemResponse> listPapers(String keyword, Integer year, int page, int size) {
        Page<Paper> paper_page = paperRepository.findAll(buildPaperSpecification(keyword, year),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.from(paper_page.map(PaperMapper::toItem));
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
        Map<Long, String> matched_titles = buildMatchedTitleMap(references);
        long outbound_count = paperRelationRepository.countBySourcePaperId(paperId);
        long inbound_count = paperRelationRepository.countByTargetPaperId(paperId);
        ParseTask latest_task = parseTaskRepository.findTopByPaperIdOrderByCreatedAtDesc(paperId).orElse(null);
        return PaperMapper.toDetail(
                paper,
                references.stream().map(reference -> PaperMapper.toReference(reference, matched_titles)).toList(),
                outbound_count,
                inbound_count,
                latest_task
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
        Paper center_paper = loadPaper(paperId);
        List<PaperRelation> relations = paperRelationRepository.findBySourcePaperIdOrTargetPaperId(paperId, paperId);
        Map<Long, Paper> paper_map = new HashMap<>();
        paper_map.put(center_paper.getId(), center_paper);
        for (PaperRelation relation : relations) {
            paper_map.put(relation.getSourcePaper().getId(), relation.getSourcePaper());
            paper_map.put(relation.getTargetPaper().getId(), relation.getTargetPaper());
        }

        List<PaperGraphResponse.Node> nodes = paper_map.values().stream()
                .map(paper -> new PaperGraphResponse.Node(
                        paper.getId(),
                        paper.getTitle(),
                        paper.getPublicationYear(),
                        paper.getId().equals(center_paper.getId())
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

        return new PaperGraphResponse(center_paper.getId(), nodes, edges);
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
        Page<ParseTask> task_page = parseTaskRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        return PageResponse.from(task_page.map(PaperMapper::toTask));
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
                String like_keyword = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), like_keyword),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("authors")), like_keyword),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("abstractText")), like_keyword),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("aiSummary")), like_keyword),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("keywords")), like_keyword)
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
        List<Long> matched_ids = references.stream()
                .map(PaperReference::getMatchedPaperId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> matched_titles = new HashMap<>();
        paperRepository.findAllById(matched_ids)
                .forEach(paper -> matched_titles.put(paper.getId(), paper.getTitle()));
        return matched_titles;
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
}
