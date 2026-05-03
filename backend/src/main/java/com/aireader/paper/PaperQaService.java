package com.aireader.paper;

import com.aireader.core.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 论文问答服务。
 */
@Service
public class PaperQaService {

    private final PaperRepository paperRepository;
    private final PaperChunkRepository paperChunkRepository;
    private final PaperRelationRepository paperRelationRepository;
    private final AiPaperClient aiPaperClient;

    public PaperQaService(
            PaperRepository paperRepository,
            PaperChunkRepository paperChunkRepository,
            PaperRelationRepository paperRelationRepository,
            AiPaperClient aiPaperClient
    ) {
        this.paperRepository = paperRepository;
        this.paperChunkRepository = paperChunkRepository;
        this.paperRelationRepository = paperRelationRepository;
        this.aiPaperClient = aiPaperClient;
    }

    /**
     * 基于指定范围执行证据驱动问答。
     *
     * @param request 问答请求
     * @return 问答响应
     */
    @Transactional(readOnly = true)
    public QaResponse ask(QaRequest request) {
        QaScope scope = request.scope() == null ? QaScope.CURRENT_PAPER : request.scope();
        List<Long> scope_paper_ids = resolveScopePaperIds(request.paperId(), scope);
        if (scope_paper_ids.isEmpty()) {
            throw new BusinessException("当前检索范围内没有可用论文");
        }

        Map<Long, String> title_map = paperRepository.findAllById(scope_paper_ids).stream()
                .collect(Collectors.toMap(Paper::getId, Paper::getTitle));
        List<AiPaperClient.RagChunk> rag_chunks = paperChunkRepository
                .findAllByPaperIdInOrderByPaperIdAscSortIndexAsc(scope_paper_ids)
                .stream()
                .limit(240)
                .map(chunk -> new AiPaperClient.RagChunk(
                        chunk.getPaper().getId(),
                        title_map.get(chunk.getPaper().getId()),
                        chunk.getSectionTitle(),
                        chunk.getPageNo(),
                        chunk.getChunkText()
                ))
                .toList();

        if (rag_chunks.isEmpty()) {
            throw new BusinessException("当前论文还没有可用于问答的解析切片");
        }

        AiPaperClient.RagQueryResponse rag_response = aiPaperClient.askQuestion(request.question(), scope, rag_chunks);
        return new QaResponse(
                rag_response.answer(),
                scope,
                rag_response.evidences().stream()
                        .map(evidence -> new QaResponse.Evidence(
                                evidence.paperId(),
                                evidence.paperTitle(),
                                evidence.sectionTitle(),
                                evidence.pageNo(),
                                evidence.excerpt(),
                                evidence.score()
                        ))
                        .toList()
        );
    }

    /**
     * 解析问答检索范围对应的论文集合。
     *
     * @param paperId 中心论文主键
     * @param scope 问答范围
     * @return 论文主键列表
     */
    private List<Long> resolveScopePaperIds(Long paperId, QaScope scope) {
        return switch (scope) {
            case CURRENT_PAPER -> List.of(requirePaperId(paperId));
            case RELATED_PAPERS -> {
                Long center_paper_id = requirePaperId(paperId);
                LinkedHashSet<Long> related_paper_ids = new LinkedHashSet<>();
                related_paper_ids.add(center_paper_id);
                paperRelationRepository.findBySourcePaperIdOrTargetPaperId(center_paper_id, center_paper_id)
                        .forEach(relation -> {
                            related_paper_ids.add(relation.getSourcePaper().getId());
                            related_paper_ids.add(relation.getTargetPaper().getId());
                        });
                yield List.copyOf(related_paper_ids);
            }
            case ENTIRE_LIBRARY -> paperRepository.findAll().stream().map(Paper::getId).toList();
        };
    }

    /**
     * 校验请求是否包含中心论文主键。
     *
     * @param paperId 论文主键
     * @return 已校验主键
     */
    private Long requirePaperId(Long paperId) {
        if (paperId == null) {
            throw new BusinessException("当前问答范围必须指定论文主键");
        }
        return paperId;
    }
}
