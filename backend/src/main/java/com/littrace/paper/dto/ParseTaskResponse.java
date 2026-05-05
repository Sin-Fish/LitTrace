package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.time.LocalDateTime;

/**
 * 瑙ｆ瀽浠诲姟鍝嶅簲銆? *
 * @param id 浠诲姟涓婚敭
 * @param paperId 璁烘枃涓婚敭
 * @param paperTitle 璁烘枃鏍囬
 * @param taskType 浠诲姟绫诲瀷
 * @param status 浠诲姟鐘舵€? * @param queueOrder 闃熷垪椤哄簭鍊? * @param errorMessage 閿欒娑堟伅
 * @param createdAt 鍒涘缓鏃堕棿
 * @param updatedAt 鏇存柊鏃堕棿
 * @param startedAt 寮€濮嬫椂闂? * @param finishedAt 瀹屾垚鏃堕棿
 */
public record ParseTaskResponse(
        Long id,
        Long paperId,
        String paperTitle,
        String paperOriginalFileName,
        TaskType taskType,
        TaskStatus status,
        long queueOrder,
        String errorMessage,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime startedAt,
        LocalDateTime finishedAt
) {
}

