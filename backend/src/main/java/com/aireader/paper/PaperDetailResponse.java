package com.aireader.paper;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 论文详情响应。
 *
 * @param id 论文主键
 * @param title 标题
 * @param authors 作者
 * @param publicationYear 年份
 * @param venue 载体
 * @param abstractText 原始摘要
 * @param aiSummary AI 阅读摘要
 * @param summaryProblem 研究问题
 * @param summaryMethod 核心方法
 * @param summaryConclusion 主要结论
 * @param summaryValue 阅读价值
 * @param keywords 关键字列表
 * @param parseStatus 解析状态
 * @param originalFileName 原文件名
 * @param filePath 文件路径
 * @param chunkCount 切片数量
 * @param outboundCitationCount 出边数量
 * @param inboundCitationCount 入边数量
 * @param references 参考文献
 * @param latestTask 最近任务
 * @param updatedAt 更新时间
 */
public record PaperDetailResponse(
        Long id,
        String title,
        String authors,
        Integer publicationYear,
        String venue,
        String abstractText,
        String aiSummary,
        String summaryProblem,
        String summaryMethod,
        String summaryConclusion,
        String summaryValue,
        List<String> keywords,
        ParseStatus parseStatus,
        String originalFileName,
        String filePath,
        int chunkCount,
        long outboundCitationCount,
        long inboundCitationCount,
        List<PaperReferenceResponse> references,
        ParseTaskResponse latestTask,
        LocalDateTime updatedAt
) {
}
