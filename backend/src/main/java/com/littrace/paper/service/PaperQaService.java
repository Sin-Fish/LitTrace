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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 鐠佺儤鏋冮梻顔剧摕閺堝秴濮熼妴?
 */
@Service
public class PaperQaService {

    private final PaperRepository paperRepository;
    private final PaperChunkRepository paperChunkRepository;
    private final PaperRelationRepository paperRelationRepository;
    private final QaSessionRepository qaSessionRepository;
    private final AiPaperClient aiPaperClient;

    public PaperQaService(
            PaperRepository paperRepository,
            PaperChunkRepository paperChunkRepository,
            PaperRelationRepository paperRelationRepository,
            QaSessionRepository qaSessionRepository,
            AiPaperClient aiPaperClient
    ) {
        this.paperRepository = paperRepository;
        this.paperChunkRepository = paperChunkRepository;
        this.paperRelationRepository = paperRelationRepository;
        this.qaSessionRepository = qaSessionRepository;
        this.aiPaperClient = aiPaperClient;
    }

    /**
     * 閸╄桨绨幐鍥х暰閼煎啫娲块幍褑顢戠拠浣瑰祦妞瑰崬濮╅梻顔剧摕閿涘苯鑻熺亸鍡曠窗鐠囨繆鎯ゆ惔鎾扁偓?
     *
     * @param request 闂傤喚鐡熺拠閿嬬湴
     * @return 闂傤喚鐡熼崫宥呯安
     */
    @Transactional
    public QaResponse ask(QaRequest request) {
        QaScope scope = request.scope() == null ? QaScope.CURRENT_PAPER : request.scope();
        Paper centerPaper = request.paperId() == null ? null : loadPaper(request.paperId());
        List<Long> scopePaperIds = resolveScopePaperIds(centerPaper, scope);
        if (scopePaperIds.isEmpty()) {
            throw new BusinessException("当前问答范围下没有可用于检索的论文内容");
        }

        Map<Long, Paper> paperMap = paperRepository.findAllById(scopePaperIds).stream()
                .collect(Collectors.toMap(Paper::getId, paper -> paper));
        List<PaperChunk> chunks = paperChunkRepository.findAllByPaperIdInOrderByPaperIdAscSortIndexAsc(scopePaperIds)
                .stream()
                .limit(240)
                .toList();
        List<AiPaperClient.RagChunk> ragChunks = chunks.stream()
                .map(chunk -> new AiPaperClient.RagChunk(
                        chunk.getPaper().getId(),
                        paperMap.get(chunk.getPaper().getId()).getTitle(),
                        chunk.getSectionTitle(),
                        chunk.getPageNo(),
                        chunk.getChunkText()
                ))
                .toList();

        if (ragChunks.isEmpty()) {
            throw new BusinessException("当前问题没有命中可用证据，暂时无法生成稳定回答");
        }

        AiPaperClient.RagQueryResponse ragResponse = aiPaperClient.askQuestion(request.question(), scope, ragChunks);

        QaSession session = QaSession.create(null, centerPaper, request.question(), scope);
        session.complete(ragResponse.answer());
        ragResponse.evidences().forEach(evidence -> session.addEvidence(QaEvidence.create(
                matchChunk(chunks, evidence),
                paperMap.get(evidence.paperId()),
                buildRelationPath(centerPaper, scope, evidence.paperId()),
                evidence.score(),
                evidence.excerpt()
        )));
        qaSessionRepository.save(session);

        return new QaResponse(
                ragResponse.answer(),
                scope,
                ragResponse.evidences().stream()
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
     * 閸掓鍤梻顔剧摕娴兼俺鐦介崢鍡楀蕉閵?
     *
     * @param paperId 閸欘垶鈧娈戠拋鐑樻瀮娑撳鏁?     * @return 娴兼俺鐦介崚妤勩€?     */
    @Transactional(readOnly = true)
    public List<QaSessionSummaryResponse> listSessions(Long paperId) {
        List<QaSession> sessions = paperId == null
                ? qaSessionRepository.findAllByOrderByUpdatedAtDesc()
                : qaSessionRepository.findAllByPaperIdOrderByUpdatedAtDesc(paperId);
        return sessions.stream()
                .map(PaperMapper::toQaSessionSummary)
                .toList();
    }

    /**
     * 閼惧嘲褰囬崡鏇氶嚋娴兼俺鐦界拠锔藉剰閵?
     *
     * @param sessionId 娴兼俺鐦芥稉濠氭暛
     * @return 娴兼俺鐦界拠锔藉剰
     */
    @Transactional(readOnly = true)
    public QaSessionDetailResponse getSession(Long sessionId) {
        QaSession session = qaSessionRepository.findWithEvidencesById(sessionId)
                .orElseThrow(() -> new BusinessException("未找到对应问答会话: " + sessionId));
        return PaperMapper.toQaSessionDetail(session);
    }

    /**
     * 鐟欙絾鐎介梻顔剧摕濡偓缁便垼瀵栭崶鏉戭嚠鎼存梻娈戠拋鐑樻瀮闂嗗棗鎮庨妴?
     *
     * @param centerPaper 娑擃厼绺剧拋鐑樻瀮
     * @param scope 闂傤喚鐡熼懠鍐ㄦ纯
     * @return 鐠佺儤鏋冩稉濠氭暛閸掓銆?     */
    private List<Long> resolveScopePaperIds(Paper centerPaper, QaScope scope) {
        return switch (scope) {
            case CURRENT_PAPER -> List.of(requirePaper(centerPaper).getId());
            case RELATED_PAPERS -> {
                Long centerPaperId = requirePaper(centerPaper).getId();
                LinkedHashSet<Long> relatedPaperIds = new LinkedHashSet<>();
                relatedPaperIds.add(centerPaperId);
                paperRelationRepository.findBySourcePaperIdOrTargetPaperId(centerPaperId, centerPaperId)
                        .forEach(relation -> {
                            relatedPaperIds.add(relation.getSourcePaper().getId());
                            relatedPaperIds.add(relation.getTargetPaper().getId());
                        });
                yield List.copyOf(relatedPaperIds);
            }
            case ENTIRE_LIBRARY -> paperRepository.findAll().stream().map(Paper::getId).toList();
        };
    }

    /**
     * 閺嶏繝鐛欑拠閿嬬湴閺勵垰鎯侀崠鍛儓娑擃厼绺剧拋鐑樻瀮閵?
     *
     * @param paper 鐠佺儤鏋冪€圭偘缍?     * @return 瀹稿弶鐗庢宀冾啈閺?
     */
    private Paper requirePaper(Paper paper) {
        if (paper == null) {
            throw new BusinessException("当前范围下没有找到可作为证据的论文分块");
        }
        return paper;
    }

    private Paper loadPaper(Long paperId) {
        return paperRepository.findById(paperId)
                .orElseThrow(() -> new BusinessException("未找到对应论文: " + paperId));
    }

    private PaperChunk matchChunk(List<PaperChunk> chunks, AiPaperClient.RagEvidence evidence) {
        return chunks.stream()
                .filter(chunk -> chunk.getPaper().getId().equals(evidence.paperId()))
                .filter(chunk -> evidence.pageNo() == null || chunk.getPageNo() == null || evidence.pageNo().equals(chunk.getPageNo()))
                .filter(chunk -> !StringUtils.hasText(evidence.sectionTitle())
                        || !StringUtils.hasText(chunk.getSectionTitle())
                        || evidence.sectionTitle().equalsIgnoreCase(chunk.getSectionTitle()))
                .filter(chunk -> !StringUtils.hasText(evidence.excerpt())
                        || chunk.getChunkText().contains(evidence.excerpt())
                        || evidence.excerpt().contains(chunk.getChunkText()))
                .min(Comparator.comparingInt(chunk -> chunk.getChunkText().length()))
                .orElseGet(() -> chunks.stream()
                        .filter(chunk -> chunk.getPaper().getId().equals(evidence.paperId()))
                        .findFirst()
                        .orElse(null));
    }

    private String buildRelationPath(Paper centerPaper, QaScope scope, Long evidencePaperId) {
        if (centerPaper == null || evidencePaperId == null || scope != QaScope.RELATED_PAPERS) {
            return null;
        }
        if (centerPaper.getId().equals(evidencePaperId)) {
            return centerPaper.getId().toString();
        }
        return centerPaper.getId() + "->" + evidencePaperId;
    }
}

