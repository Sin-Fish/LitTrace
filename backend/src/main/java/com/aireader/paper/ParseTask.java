package com.aireader.paper;

import com.aireader.core.exception.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 论文解析任务实体。
 */
@Entity
@Table(name = "parse_task")
public class ParseTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paper_id", nullable = false)
    private Paper paper;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 32)
    private TaskType taskType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TaskStatus status;

    @Column(name = "queue_order", nullable = false)
    private long queueOrder;

    @Lob
    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    protected ParseTask() {
    }

    private ParseTask(Paper paper, long queueOrder) {
        this.paper = paper;
        this.taskType = TaskType.PAPER_PARSE;
        this.status = TaskStatus.PENDING;
        this.queueOrder = queueOrder;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    /**
     * 创建新的解析任务。
     *
     * @param paper 所属论文
     * @return 解析任务
     */
    public static ParseTask create(Paper paper) {
        return new ParseTask(paper, System.currentTimeMillis());
    }

    /**
     * 创建新的解析任务并指定排队顺序。
     *
     * @param paper 所属论文
     * @param queueOrder 排队顺序
     * @return 解析任务
     */
    public static ParseTask create(Paper paper, long queueOrder) {
        return new ParseTask(paper, queueOrder);
    }

    /**
     * 标记为处理中。
     */
    public void markProcessing() {
        this.status = TaskStatus.PROCESSING;
        this.errorMessage = null;
        this.startedAt = LocalDateTime.now();
        this.finishedAt = null;
        touch();
    }

    /**
     * 标记为成功结束。
     */
    public void markSuccess() {
        this.status = TaskStatus.SUCCESS;
        this.errorMessage = null;
        this.finishedAt = LocalDateTime.now();
        touch();
    }

    /**
     * 标记为失败结束。
     *
     * @param errorMessage 错误消息
     */
    public void markFailed(String errorMessage) {
        this.status = TaskStatus.FAILED;
        this.errorMessage = errorMessage;
        this.finishedAt = LocalDateTime.now();
        touch();
    }

    /**
     * 将任务前置到队头。
     *
     * @param queueOrder 新的队列顺序
     */
    public void moveToFront(long queueOrder) {
        ensureStatus(TaskStatus.PENDING, "只有排队中的任务可以前置");
        this.queueOrder = queueOrder;
        touch();
    }

    /**
     * 暂停一个尚未开始的任务。
     */
    public void pause() {
        ensureStatus(TaskStatus.PENDING, "只有排队中的任务可以暂停");
        this.status = TaskStatus.PAUSED;
        touch();
    }

    /**
     * 恢复一个已暂停的任务。
     */
    public void resume() {
        ensureStatus(TaskStatus.PAUSED, "只有暂停中的任务可以恢复");
        this.status = TaskStatus.PENDING;
        touch();
    }

    /**
     * 重置任务以支持重试。
     *
     * @param queueOrder 新的队列顺序
     */
    public void resetForRetry(long queueOrder) {
        if (this.status == TaskStatus.PROCESSING) {
            throw new BusinessException("处理中任务不能直接重试");
        }
        this.status = TaskStatus.PENDING;
        this.queueOrder = queueOrder;
        this.errorMessage = null;
        this.startedAt = null;
        this.finishedAt = null;
        touch();
    }

    public Long getId() {
        return id;
    }

    public Paper getPaper() {
        return paper;
    }

    public TaskType getTaskType() {
        return taskType;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public long getQueueOrder() {
        return queueOrder;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    private void ensureStatus(TaskStatus expectedStatus, String message) {
        if (this.status != expectedStatus) {
            throw new BusinessException(message);
        }
    }

    private void touch() {
        this.updatedAt = LocalDateTime.now();
    }
}
