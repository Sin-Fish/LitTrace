package com.aireader.paper;

/**
 * 参考文献响应结构。
 *
 * @param id 主键
 * @param rawReference 原始参考文献字符串
 * @param refTitle 提取标题
 * @param refAuthors 提取作者
 * @param refYear 提取年份
 * @param matchedPaperId 匹配到的论文主键
 * @param matchedPaperTitle 匹配到的论文标题
 * @param matchScore 匹配分值
 */
public record PaperReferenceResponse(
        Long id,
        String rawReference,
        String refTitle,
        String refAuthors,
        Integer refYear,
        Long matchedPaperId,
        String matchedPaperTitle,
        Double matchScore
) {
}
