package com.aireader.paper;

import java.util.List;

/**
 * 管理端论文修正请求。
 *
 * @param title 标题
 * @param authors 作者
 * @param publicationYear 年份
 * @param venue 载体
 * @param abstractText 原始摘要
 * @param aiSummary AI 摘要
 * @param summaryProblem 研究问题
 * @param summaryMethod 核心方法
 * @param summaryConclusion 主要结论
 * @param summaryValue 阅读价值
 * @param keywords 关键字列表
 */
public record UpdatePaperRequest(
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
        List<String> keywords
) {
}
