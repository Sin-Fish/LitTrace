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

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Pulls pending parse tasks from the database queue and hands them to the worker.
 */
@Service
public class PaperTaskDispatcher {

    private static final int MAX_CONCURRENT_TASKS = 2;

    private final ParseTaskRepository parseTaskRepository;
    private final PaperParsingTxService paperParsingTxService;
    private final PaperParsingWorker paperParsingWorker;
    private final AtomicBoolean dispatching = new AtomicBoolean(false);

    public PaperTaskDispatcher(
            ParseTaskRepository parseTaskRepository,
            PaperParsingTxService paperParsingTxService,
            PaperParsingWorker paperParsingWorker
    ) {
        this.parseTaskRepository = parseTaskRepository;
        this.paperParsingTxService = paperParsingTxService;
        this.paperParsingWorker = paperParsingWorker;
    }

    /**
     * Periodically pull tasks from the queue so uploads and resumes can continue automatically.
     */
    @Scheduled(fixedDelay = 1000L)
    public void scheduledDispatch() {
        dispatchPendingTasks();
    }

    /**
     * Dispatch as many pending tasks as current concurrency allows.
     */
    public void dispatchPendingTasks() {
        if (!dispatching.compareAndSet(false, true)) {
            return;
        }

        try {
            while (parseTaskRepository.countByStatus(TaskStatus.PROCESSING) < MAX_CONCURRENT_TASKS) {
                PaperParsingTxService.TaskExecutionClaim claim = paperParsingTxService.claimNextPendingTask();
                if (claim == null) {
                    break;
                }
                paperParsingWorker.processClaimedTask(claim.taskId(), claim.filePath());
            }
        } finally {
            dispatching.set(false);
        }
    }
}

