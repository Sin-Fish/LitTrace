package com.littrace.paper.domain;

import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.dto.UpdatePaperRequest;

import com.littrace.core.exception.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 璁烘枃瑙ｆ瀽浠诲姟瀹炰綋銆? */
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

    @Column(name = "error_message", columnDefinition = "TEXT")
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
     * 鍒涘缓鏂扮殑瑙ｆ瀽浠诲姟銆?     *
     * @param paper 鎵€灞炶鏂?     * @return 瑙ｆ瀽浠诲姟
     */
    public static ParseTask create(Paper paper) {
        return new ParseTask(paper, System.currentTimeMillis());
    }

    /**
     * 鍒涘缓鏂扮殑瑙ｆ瀽浠诲姟骞舵寚瀹氭帓闃熼『搴忋€?     *
     * @param paper 鎵€灞炶鏂?     * @param queueOrder 鎺掗槦椤哄簭
     * @return 瑙ｆ瀽浠诲姟
     */
    public static ParseTask create(Paper paper, long queueOrder) {
        return new ParseTask(paper, queueOrder);
    }

    /**
     * 鏍囪涓哄鐞嗕腑銆?     */
    public void markProcessing() {
        this.status = TaskStatus.PROCESSING;
        this.errorMessage = null;
        this.startedAt = LocalDateTime.now();
        this.finishedAt = null;
        touch();
    }

    /**
     * 鏍囪涓烘垚鍔熺粨鏉熴€?     */
    public void markSuccess() {
        this.status = TaskStatus.SUCCESS;
        this.errorMessage = null;
        this.finishedAt = LocalDateTime.now();
        touch();
    }

    /**
     * 鏍囪涓哄け璐ョ粨鏉熴€?     *
     * @param errorMessage 閿欒娑堟伅
     */
    public void markFailed(String errorMessage) {
        this.status = TaskStatus.FAILED;
        this.errorMessage = errorMessage;
        this.finishedAt = LocalDateTime.now();
        touch();
    }

    /**
     * 灏嗕换鍔″墠缃埌闃熷ご銆?     *
     * @param queueOrder 鏂扮殑闃熷垪椤哄簭
     */
    public void moveToFront(long queueOrder) {
        ensureStatus(TaskStatus.PENDING, "鍙湁鎺掗槦涓殑浠诲姟鍙互鍓嶇疆");
        this.queueOrder = queueOrder;
        touch();
    }

    /**
     * 鏆傚仠涓€涓皻鏈紑濮嬬殑浠诲姟銆?     */
    public void pause() {
        ensureStatus(TaskStatus.PENDING, "鍙湁鎺掗槦涓殑浠诲姟鍙互鏆傚仠");
        this.status = TaskStatus.PAUSED;
        touch();
    }

    /**
     * 鎭㈠涓€涓凡鏆傚仠鐨勪换鍔°€?     */
    public void resume() {
        ensureStatus(TaskStatus.PAUSED, "鍙湁鏆傚仠涓殑浠诲姟鍙互鎭㈠");
        this.status = TaskStatus.PENDING;
        touch();
    }

    /**
     * 閲嶇疆浠诲姟浠ユ敮鎸侀噸璇曘€?     *
     * @param queueOrder 鏂扮殑闃熷垪椤哄簭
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

