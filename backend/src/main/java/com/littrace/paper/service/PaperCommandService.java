package com.littrace.paper.service;

import com.littrace.core.api.PageResponse;
import com.littrace.core.config.StorageProperties;
import com.littrace.core.exception.BusinessException;
import com.littrace.core.util.BigramSimilarityCalculator;
import com.littrace.core.util.TextNormalizer;
import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.domain.*;
import com.littrace.paper.dto.*;
import com.littrace.paper.mapper.PaperMapper;
import com.littrace.paper.repository.*;
import com.littrace.paper.worker.PaperParsingWorker;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles write-side paper operations.
 */
@Service
public class PaperCommandService {

    private static final List<TaskStatus> QUEUE_ORDER_STATUSES = List.of(TaskStatus.PENDING, TaskStatus.PAUSED);

    private final PaperRepository paperRepository;
    private final ParseTaskRepository parseTaskRepository;
    private final PaperStorageService paperStorageService;
    private final PaperTaskDispatcher paperTaskDispatcher;
    private final PaperRelationService paperRelationService;
    private final PaperQueryService paperQueryService;

    public PaperCommandService(
            PaperRepository paperRepository,
            ParseTaskRepository parseTaskRepository,
            PaperStorageService paperStorageService,
            PaperTaskDispatcher paperTaskDispatcher,
            PaperRelationService paperRelationService,
            PaperQueryService paperQueryService
    ) {
        this.paperRepository = paperRepository;
        this.parseTaskRepository = parseTaskRepository;
        this.paperStorageService = paperStorageService;
        this.paperTaskDispatcher = paperTaskDispatcher;
        this.paperRelationService = paperRelationService;
        this.paperQueryService = paperQueryService;
    }

    /**
     * Store uploaded PDFs and enqueue one parsing task per file.
     *
     * @param files uploaded files
     * @return upload result
     */
    public PaperUploadResponse uploadPapers(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new BusinessException("请至少选择一个 PDF 文件");
        }

        List<Long> paperIds = new ArrayList<>();
        List<Long> taskIds = new ArrayList<>();
        long nextQueueOrder = nextQueueOrder();

        for (MultipartFile file : files) {
            PaperStorageService.StoredPaperFile storedFile = paperStorageService.store(file);
            Paper paper = paperRepository.saveAndFlush(
                    Paper.create(storedFile.originalFileName(), storedFile.filePath().toString())
            );
            ParseTask parseTask = parseTaskRepository.saveAndFlush(ParseTask.create(paper, nextQueueOrder++));
            paperIds.add(paper.getId());
            taskIds.add(parseTask.getId());
        }

        dispatchQueueAfterCommit();
        return new PaperUploadResponse(files.size(), paperIds, taskIds);
    }

    /**
     * Update paper metadata manually.
     *
     * @param paperId paper id
     * @param request metadata update payload
     * @return updated paper detail
     */
    @Transactional
    public PaperDetailResponse updatePaper(Long paperId, UpdatePaperRequest request) {
        Paper paper = paperRepository.findById(paperId)
                .orElseThrow(() -> new BusinessException("未找到对应论文"));
        paper.updateMetadata(request);
        paperRelationService.rebuildAllRelations();
        return paperQueryService.getPaperDetail(paperId);
    }

    /**
     * Reset a failed task and enqueue it again.
     *
     * @param taskId task id
     */
    @Transactional
    public void retryTask(Long taskId) {
        ParseTask parseTask = loadTask(taskId);
        parseTask.resetForRetry(nextQueueOrder());
        parseTask.getPaper().markQueued();
        dispatchQueueAfterCommit();
    }

    /**
     * Move a pending task to the front of the queue.
     *
     * @param taskId task id
     */
    @Transactional
    public void moveTaskToFront(Long taskId) {
        ParseTask parseTask = loadTask(taskId);
        parseTask.moveToFront(nextFrontQueueOrder());
        dispatchQueueAfterCommit();
    }

    /**
     * Pause a queued task.
     *
     * @param taskId task id
     */
    @Transactional
    public void pauseTask(Long taskId) {
        ParseTask parseTask = loadTask(taskId);
        parseTask.pause();
    }

    /**
     * Resume a paused task.
     *
     * @param taskId task id
     */
    @Transactional
    public void resumeTask(Long taskId) {
        ParseTask parseTask = loadTask(taskId);
        parseTask.resume();
        parseTask.getPaper().markQueued();
        dispatchQueueAfterCommit();
    }

    /**
     * Delete a task. If the underlying paper has no remaining tasks and was never parsed successfully,
     * the placeholder paper record and stored file are removed as well.
     *
     * @param taskId task id
     */
    @Transactional
    public void deleteTask(Long taskId) {
        ParseTask parseTask = loadTask(taskId);
        if (parseTask.getStatus() == TaskStatus.PROCESSING) {
            throw new BusinessException("处理中任务不能删除");
        }

        Paper paper = parseTask.getPaper();
        Long paperId = paper.getId();
        String filePath = paper.getFilePath();
        ParseStatus parseStatus = paper.getParseStatus();

        parseTaskRepository.delete(parseTask);
        parseTaskRepository.flush();

        if (parseTaskRepository.countByPaperId(paperId) == 0 && parseStatus != ParseStatus.READY) {
            paperRepository.delete(paper);
            paperRepository.flush();
            paperStorageService.deleteStoredFile(filePath);
        }

        dispatchQueueAfterCommit();
    }

    private ParseTask loadTask(Long taskId) {
        return parseTaskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException("未找到对应解析任务"));
    }

    private long nextQueueOrder() {
        return Math.max(System.currentTimeMillis(), parseTaskRepository.findMaxQueueOrderByStatuses(QUEUE_ORDER_STATUSES) + 1L);
    }

    private long nextFrontQueueOrder() {
        return parseTaskRepository.findMinQueueOrderByStatuses(QUEUE_ORDER_STATUSES) - 1L;
    }

    private void dispatchQueueAfterCommit() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            paperTaskDispatcher.dispatchPendingTasks();
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                paperTaskDispatcher.dispatchPendingTasks();
            }
        });
    }
}

