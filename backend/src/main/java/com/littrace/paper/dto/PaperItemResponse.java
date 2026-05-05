package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 璁烘枃鍒楄〃椤瑰搷搴斻€? *
 * @param id 璁烘枃涓婚敭
 * @param title 鏍囬
 * @param authors 浣滆€? * @param publicationYear 骞翠唤
 * @param venue 杞戒綋
 * @param aiSummary AI 鎽樿
 * @param keywords 鍏抽敭瀛? * @param parseStatus 瑙ｆ瀽鐘舵€? * @param createdAt 鍒涘缓鏃堕棿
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

