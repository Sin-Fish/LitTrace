package com.littrace.paper.worker;

import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.domain.*;
import com.littrace.paper.service.*;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Coordinates asynchronous paper parsing work.
 */
@Service
public class PaperParsingWorker {

    private final AiPaperClient aiPaperClient;
    private final PaperRelationService paperRelationService;
    private final PaperParsingTxService paperParsingTxService;

    public PaperParsingWorker(
            AiPaperClient aiPaperClient,
            PaperRelationService paperRelationService,
            PaperParsingTxService paperParsingTxService
    ) {
        this.aiPaperClient = aiPaperClient;
        this.paperRelationService = paperRelationService;
        this.paperParsingTxService = paperParsingTxService;
    }

    /**
     * Parse one paper task synchronously after claiming it inside the current thread.
     *
     * @param taskId task id
     */
    public void processTask(Long taskId) {
        String filePath = paperParsingTxService.markTaskProcessing(taskId);
        runParsing(taskId, filePath);
    }

    /**
     * Parse one already-claimed paper task on the dedicated async executor.
     *
     * @param taskId task id
     * @param filePath paper file path
     */
    @Async("paperTaskExecutor")
    public void processClaimedTask(Long taskId, String filePath) {
        runParsing(taskId, filePath);
    }

    private void runParsing(Long taskId, String filePath) {
        try {
            AiPaperClient.ParsePdfResponse parseResult = aiPaperClient.parsePaper(filePath);
            paperParsingTxService.saveParseResult(taskId, parseResult);
            paperRelationService.rebuildAllRelations();
        } catch (Exception exception) {
            paperParsingTxService.markTaskFailed(taskId, "解析失败: " + exception.getMessage());
        }
    }
}

