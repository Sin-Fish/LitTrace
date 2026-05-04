package com.aireader.paper;

import com.aireader.core.util.TextNormalizer;

import java.util.List;
import java.util.Map;

/**
 * 论文模块对象映射工具。
 */
public final class PaperMapper {

    private PaperMapper() {
    }

    /**
     * 将论文实体转换为列表项。
     *
     * @param paper 论文实体
     * @return 列表项响应
     */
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
     * 将参考文献实体转换为响应。
     *
     * @param reference 参考文献实体
     * @param matchedTitles 已匹配论文标题表
     * @return 响应结构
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
     * 将论文详情转为响应。
     *
     * @param paper 论文实体
     * @param references 参考文献响应
     * @param outboundCount 出边数量
     * @param inboundCount 入边数量
     * @param latestTask 最近任务
     * @return 详情响应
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
     * 将解析任务转换为响应。
     *
     * @param task 解析任务
     * @return 任务响应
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
}
