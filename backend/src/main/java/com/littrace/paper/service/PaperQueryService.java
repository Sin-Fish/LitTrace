package com.littrace.paper.service;

import com.littrace.core.api.PageResponse;
import com.littrace.core.config.StorageProperties;
import com.littrace.core.exception.BusinessException;
import com.littrace.core.util.BigramSimilarityCalculator;
import com.littrace.core.util.TextNormalizer;
import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.domain.*;
import com.littrace.paper.dto.*;
import com.littrace.paper.mapper.PaperMapper;
import com.littrace.paper.repository.*;
import com.littrace.paper.worker.PaperParsingWorker;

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
 * 璁烘枃璇绘搷浣滄湇鍔°€? */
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
     * 鍒嗛〉鏌ヨ璁烘枃鍒楄〃銆?     *
     * @param keyword 鎼滅储鍏抽敭璇?     * @param year 骞翠唤绛涢€?     * @param page 椤靛彿
     * @param size 椤靛ぇ灏?     * @return 鍒嗛〉缁撴灉
     */
    public PageResponse<PaperItemResponse> listPapers(String keyword, Integer year, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(paperRepository.findAll(buildPaperSpecification(keyword, year), pageRequest).map(PaperMapper::toItem));
    }

    /**
     * 鑾峰彇璁烘枃璇︽儏銆?     *
     * @param paperId 璁烘枃涓婚敭
     * @return 璇︽儏缁撴瀯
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
     * 鑾峰彇鍗曠瘒璁烘枃鐨勫紩鐢ㄥ浘璋便€?     *
     * @param paperId 璁烘枃涓婚敭
     * @return 鍥捐氨鍝嶅簲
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
     * 鍒嗛〉璇诲彇浠诲姟鍒楄〃銆?     *
     * @param page 椤靛彿
     * @param size 椤靛ぇ灏?     * @return 浠诲姟鍒嗛〉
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
     * 閸掑棝銆夌拠璇插絿閸忓磭閮撮崚妤勩€冮敍灞藉讲閹稿顔戦弬鍥瘱閸ョ绻冨銈冣偓?
     *
     * @param paperId 閸欘垶鈧娈戠拋鐑樻瀮娑撳鏁?     * @param page 妞ら潧褰?     * @param size 妞ら潧銇囩亸?
     * @return 閸忓磭閮撮崚鍡涖€?     */
    @Transactional(readOnly = true)
    public PageResponse<AdminRelationResponse> listRelations(Long paperId, int page, int size) {
        List<PaperRelation> sortedRelations = (paperId == null
                ? paperRelationRepository.findAll()
                : paperRelationRepository.findAllBySourcePaperIdOrTargetPaperIdOrderByConfidenceDesc(paperId, paperId))
                .stream()
                .sorted(Comparator
                        .comparing(PaperRelation::getConfidence, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(relation -> relation.getSourcePaper().getTitle().toLowerCase())
                        .thenComparing(relation -> relation.getTargetPaper().getTitle().toLowerCase()))
                .toList();
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        int fromIndex = Math.min(safePage * safeSize, sortedRelations.size());
        int toIndex = Math.min(fromIndex + safeSize, sortedRelations.size());
        PageImpl<PaperRelation> relationPage = new PageImpl<>(
                sortedRelations.subList(fromIndex, toIndex),
                PageRequest.of(safePage, safeSize),
                sortedRelations.size()
        );
        return PageResponse.from(relationPage.map(PaperMapper::toAdminRelation));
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
     * 鎸夋潯浠舵瀯閫犺鏂囨煡璇㈣鏍笺€?     *
     * @param keyword 鍏抽敭璇?     * @param year 骞翠唤
     * @return 鏌ヨ瑙勬牸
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
     * 鏍规嵁鍙傝€冩枃鐚瀯閫犲尮閰嶆爣棰樿〃銆?     *
     * @param references 鍙傝€冩枃鐚垪琛?     * @return 鍖归厤鏍囬琛?     */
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
     * 璇诲彇璁烘枃骞跺湪涓嶅瓨鍦ㄦ椂鎶涢敊銆?     *
     * @param paperId 璁烘枃涓婚敭
     * @return 璁烘枃瀹炰綋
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

