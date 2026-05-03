package com.aireader.paper;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 论文列表项响应。
 *
 * @param id 论文主键
 * @param title 标题
 * @param authors 作者
 * @param publicationYear 年份
 * @param venue 载体
 * @param aiSummary AI 摘要
 * @param keywords 关键字
 * @param parseStatus 解析状态
 * @param createdAt 创建时间
 */
public record PaperItemResponse(
        Long id,
        String title,
        String authors,
        Integer publicationYear,
        String venue,
        String aiSummary,
        List<String> keywords,
        ParseStatus parseStatus,
        LocalDateTime createdAt
) {
}
