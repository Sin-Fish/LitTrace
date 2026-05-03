package com.aireader.paper;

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

    @Lob
    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    protected ParseTask() {
    }

    private ParseTask(Paper paper) {
        this.paper = paper;
        this.taskType = TaskType.PAPER_PARSE;
        this.status = TaskStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    /**
     * 创建新的解析任务。
     *
     * @param paper 所属论文
     * @return 解析任务
     */
    public static ParseTask create(Paper paper) {
        return new ParseTask(paper);
    }

    /**
     * 标记为处理中。
     */
    public void markProcessing() {
        this.status = TaskStatus.PROCESSING;
        this.errorMessage = null;
        this.startedAt = LocalDateTime.now();
        this.finishedAt = null;
    }

    /**
     * 标记为成功结束。
     */
    public void markSuccess() {
        this.status = TaskStatus.SUCCESS;
        this.errorMessage = null;
        this.finishedAt = LocalDateTime.now();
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
    }

    /**
     * 重置任务以支持重试。
     */
    public void resetForRetry() {
        this.status = TaskStatus.PENDING;
        this.errorMessage = null;
        this.startedAt = null;
        this.finishedAt = null;
    }

    /**
     * 获取主键。
     *
     * @return 主键
     */
    public Long getId() {
        return id;
    }

    /**
     * 获取所属论文。
     *
     * @return 论文实体
     */
    public Paper getPaper() {
        return paper;
    }

    /**
     * 获取任务类型。
     *
     * @return 任务类型
     */
    public TaskType getTaskType() {
        return taskType;
    }

    /**
     * 获取任务状态。
     *
     * @return 任务状态
     */
    public TaskStatus getStatus() {
        return status;
    }

    /**
     * 获取错误消息。
     *
     * @return 错误消息
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * 获取创建时间。
     *
     * @return 创建时间
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 获取开始时间。
     *
     * @return 开始时间
     */
    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    /**
     * 获取完成时间。
     *
     * @return 完成时间
     */
    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }
}
