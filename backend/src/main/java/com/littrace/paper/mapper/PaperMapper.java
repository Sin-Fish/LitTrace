package com.littrace.paper.mapper;

import com.littrace.core.util.TextNormalizer;
import com.littrace.paper.domain.*;
import com.littrace.paper.dto.*;

import java.util.List;
import java.util.Map;

/**
 * 璁烘枃妯″潡瀵硅薄鏄犲皠宸ュ叿銆? */
public final class PaperMapper {

    private PaperMapper() {
    }

    /**
     * 灏嗚鏂囧疄浣撹浆鎹负鍒楄〃椤广€?     *
     * @param paper 璁烘枃瀹炰綋
     * @return 鍒楄〃椤瑰搷搴?     */
    public static PaperItemResponse toItem(Paper paper) {
        return new PaperItemResponse(
                paper.getId(),
                paper.getTitle(),
                paper.getAuthors(),
                paper.getPublicationYear(),
                paper.getVenue(),
                paper.getAiSummary(),
                paper.keywordList(),
                paper.getParseStatus(),
                paper.getCreatedAt()
        );
    }

    /**
     * 灏嗗弬鑰冩枃鐚疄浣撹浆鎹负鍝嶅簲銆?     *
     * @param reference 鍙傝€冩枃鐚疄浣?     * @param matchedTitles 宸插尮閰嶈鏂囨爣棰樿〃
     * @return 鍝嶅簲缁撴瀯
     */
    public static PaperReferenceResponse toReference(PaperReference reference, Map<Long, String> matchedTitles) {
        return new PaperReferenceResponse(
                reference.getId(),
                reference.getRawReference(),
                reference.getRefTitle(),
                reference.getRefAuthors(),
                reference.getRefYear(),
                reference.getMatchedPaperId(),
                matchedTitles.get(reference.getMatchedPaperId()),
                reference.getMatchScore()
        );
    }

    /**
     * 灏嗚鏂囪鎯呰浆涓哄搷搴斻€?     *
     * @param paper 璁烘枃瀹炰綋
     * @param references 鍙傝€冩枃鐚搷搴?     * @param outboundCount 鍑鸿竟鏁伴噺
     * @param inboundCount 鍏ヨ竟鏁伴噺
     * @param latestTask 鏈€杩戜换鍔?     * @return 璇︽儏鍝嶅簲
     */
    public static PaperDetailResponse toDetail(
            Paper paper,
            List<PaperReferenceResponse> references,
            long outboundCount,
            long inboundCount,
            ParseTask latestTask
    ) {
        return new PaperDetailResponse(
                paper.getId(),
                paper.getTitle(),
                paper.getAuthors(),
                paper.getPublicationYear(),
                paper.getVenue(),
                paper.getAbstractText(),
                paper.getAiSummary(),
                paper.getSummaryProblem(),
                paper.getSummaryMethod(),
                paper.getSummaryConclusion(),
                paper.getSummaryValue(),
                TextNormalizer.splitKeywords(paper.getKeywords()),
                paper.getParseStatus(),
                paper.getOriginalFileName(),
                paper.getFilePath(),
                paper.getChunks().size(),
                outboundCount,
                inboundCount,
                references,
                latestTask == null ? null : toTask(latestTask),
                paper.getUpdatedAt()
        );
    }

    /**
     * 灏嗚В鏋愪换鍔¤浆鎹负鍝嶅簲銆?     *
     * @param task 瑙ｆ瀽浠诲姟
     * @return 浠诲姟鍝嶅簲
     */
    public static ParseTaskResponse toTask(ParseTask task) {
        return new ParseTaskResponse(
                task.getId(),
                task.getPaper().getId(),
                task.getPaper().getTitle(),
                task.getPaper().getOriginalFileName(),
                task.getTaskType(),
                task.getStatus(),
                task.getQueueOrder(),
                task.getErrorMessage(),
                task.getCreatedAt(),
                task.getUpdatedAt(),
                task.getStartedAt(),
                task.getFinishedAt()
        );
    }

    /**
     * 鐏忓捈A 娴兼俺鐦芥潪顒佸床娑撳搫鍨悰銊┿€嶉妴?
     *
     * @param session 娴兼俺鐦界€圭偘缍?     * @return 娴兼俺鐦介崚妤勩€冩い鐟版惙鎼?
     */
    public static QaSessionSummaryResponse toQaSessionSummary(QaSession session) {
        Paper paper = session.getPaper();
        return new QaSessionSummaryResponse(
                session.getId(),
                paper == null ? null : paper.getId(),
                paper == null ? null : paper.getTitle(),
                session.getTitle(),
                session.getQuestion(),
                session.getScope(),
                session.getSummary(),
                session.isArchived(),
                0,
                session.getCreatedAt(),
                session.getUpdatedAt()
        );
    }

    /**
     * 鐏忓捈A 娴兼俺鐦芥潪顒佸床娑撻缚顕涢幆鍛惙鎼存柣鈧?
     *
     * @param session 娴兼俺鐦界€圭偘缍?     * @return 娴兼俺鐦界拠锔藉剰閸濆秴绨?     */
    public static QaSessionDetailResponse toQaSessionDetail(QaSession session) {
        Paper paper = session.getPaper();
        return new QaSessionDetailResponse(
                session.getId(),
                paper == null ? null : paper.getId(),
                paper == null ? null : paper.getTitle(),
                session.getTitle(),
                session.getSummary(),
                session.getQuestion(),
                session.getAnswer(),
                session.getScope(),
                session.isArchived(),
                session.isShowEvidence(),
                session.isShowSources(),
                session.isShowPageNumbers(),
                session.getCreatedAt(),
                session.getUpdatedAt(),
                List.of(),
                session.getEvidences().stream()
                        .map(PaperMapper::toQaEvidence)
                        .toList()
        );
    }

    /**
     * 鐏忓捈A 鐠囦焦宓佹潪顒佸床娑撳搫鎼锋惔鏂烩偓?
     *
     * @param evidence 鐠囦焦宓佺€圭偘缍?     * @return 鐠囦焦宓侀崫宥呯安
     */
    public static QaSessionDetailResponse.Evidence toQaEvidence(QaEvidence evidence) {
        Paper paper = evidence.getPaper();
        PaperChunk chunk = evidence.getChunk();
        return new QaSessionDetailResponse.Evidence(
                evidence.getId(),
                paper == null ? null : paper.getId(),
                paper == null ? null : paper.getTitle(),
                chunk == null ? null : chunk.getId(),
                chunk == null ? null : chunk.getSectionTitle(),
                chunk == null ? null : chunk.getPageNo(),
                evidence.getRelationPath(),
                evidence.getQuoteText(),
                evidence.getScore()
        );
    }

    /**
     * 鐏忓棙甯归懡鎰偓娆撯偓澶庮啈閺傚洩娴嗛幑顫礋閸濆秴绨查妴?
     *
     * @param externalPaper 閹恒劏宕橀崐娆撯偓澶婄杽娴?
     * @return 閸濆秴绨茬紒鎾寸€?     */
    public static ExternalPaperResponse toExternalPaper(ExternalPaper externalPaper) {
        return new ExternalPaperResponse(
                externalPaper.getId(),
                externalPaper.getTitle(),
                externalPaper.getAuthors(),
                externalPaper.getYear(),
                externalPaper.getAbstractText(),
                externalPaper.getUrl(),
                externalPaper.getSource(),
                externalPaper.getStatus(),
                externalPaper.getCreatedAt()
        );
    }

    /**
     * 鐏忓棗鍙х化璇茬杽娴ｆ捁娴嗛幑顫礋缁狅紕鎮婄粩顖氭惙鎼存柣鈧?
     *
     * @param relation 閸忓磭閮寸€圭偘缍?     * @return 閸忓磭閮撮崫宥呯安
     */
    public static AdminRelationResponse toAdminRelation(PaperRelation relation) {
        return new AdminRelationResponse(
                relation.getId(),
                relation.getSourcePaper().getId(),
                relation.getSourcePaper().getTitle(),
                relation.getTargetPaper().getId(),
                relation.getTargetPaper().getTitle(),
                relation.getRelationType(),
                relation.getConfidence(),
                relation.getEvidence()
        );
    }
}

