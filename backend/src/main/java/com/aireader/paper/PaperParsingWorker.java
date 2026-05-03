package com.aireader.paper;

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
     * Parse one paper task on the dedicated async executor.
     *
     * @param taskId task id
     */
    @Async("paperTaskExecutor")
    public void processTask(Long taskId) {
        String filePath = null;
        try {
            filePath = paperParsingTxService.markTaskProcessing(taskId);
            AiPaperClient.ParsePdfResponse parseResult = aiPaperClient.parsePaper(filePath);
            paperParsingTxService.saveParseResult(taskId, parseResult);
            paperRelationService.rebuildAllRelations();
        } catch (Exception exception) {
            paperParsingTxService.markTaskFailed(taskId, filePath == null
                    ? exception.getMessage()
                    : "解析失败：" + exception.getMessage());
        }
    }
}
