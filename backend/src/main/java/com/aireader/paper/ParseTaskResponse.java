package com.aireader.paper;

import java.time.LocalDateTime;

/**
 * 解析任务响应。
 *
 * @param id 任务主键
 * @param paperId 论文主键
 * @param paperTitle 论文标题
 * @param taskType 任务类型
 * @param status 任务状态
 * @param queueOrder 队列顺序值
 * @param errorMessage 错误消息
 * @param createdAt 创建时间
 * @param updatedAt 更新时间
 * @param startedAt 开始时间
 * @param finishedAt 完成时间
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
