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

import java.util.ArrayList;
import java.util.List;

/**
 * 瑙ｆ瀽浠诲姟浜嬪姟鎬ф寔涔呭寲鎿嶄綔銆? */
@Service
public class PaperParsingTxService {

    private final ParseTaskRepository parseTaskRepository;

    public PaperParsingTxService(ParseTaskRepository parseTaskRepository) {
        this.parseTaskRepository = parseTaskRepository;
    }

    /**
     * 璁ら涓嬩竴涓緟鎵ц浠诲姟骞舵爣璁颁负澶勭悊涓€?     *
     * @return 浠诲姟鎵ц淇℃伅锛涜嫢鏃犲緟鎵ц浠诲姟鍒欒繑鍥?null
     */
    @Transactional
    public TaskExecutionClaim claimNextPendingTask() {
        ParseTask parseTask = parseTaskRepository.findTopByStatusOrderByQueueOrderAscCreatedAtAsc(TaskStatus.PENDING)
                .orElse(null);
        if (parseTask == null) {
            return null;
        }
        parseTask.markProcessing();
        parseTask.getPaper().markProcessing();
        return new TaskExecutionClaim(parseTask.getId(), parseTask.getPaper().getFilePath());
    }

    /**
     * Mark a task and its paper as processing, then return the paper path.
     *
     * @param taskId task id
     * @return paper file path
     */
    @Transactional
    public String markTaskProcessing(Long taskId) {
        ParseTask parseTask = loadTask(taskId);
        parseTask.markProcessing();
        parseTask.getPaper().markProcessing();
        return parseTask.getPaper().getFilePath();
    }

    /**
     * Persist parse output and mark the task as successful.
     *
     * @param taskId task id
     * @param parseResult parse result
     */
    @Transactional
    public void saveParseResult(Long taskId, AiPaperClient.ParsePdfResponse parseResult) {
        ParseTask parseTask = loadTask(taskId);
        Paper paper = parseTask.getPaper();
        paper.applyParseResult(parseResult);
        paper.replaceChunks(buildChunks(parseResult.chunks()));
        paper.replaceReferences(buildReferences(parseResult.references()));
        parseTask.markSuccess();
    }

    /**
     * Mark a task and its paper as failed.
     *
     * @param taskId task id
     * @param message failure message
     */
    @Transactional
    public void markTaskFailed(Long taskId, String message) {
        ParseTask parseTask = loadTask(taskId);
        parseTask.markFailed(message);
        parseTask.getPaper().markFailed();
    }

    private List<PaperChunk> buildChunks(List<AiPaperClient.ChunkItem> chunkItems) {
        List<PaperChunk> chunks = new ArrayList<>();
        for (int index = 0; index < chunkItems.size(); index++) {
            AiPaperClient.ChunkItem chunkItem = chunkItems.get(index);
            chunks.add(PaperChunk.create(
                    chunkItem.sectionTitle(),
                    chunkItem.pageNo(),
                    chunkItem.chunkText(),
                    chunkItem.embeddingId(),
                    index
            ));
        }
        return chunks;
    }

    private List<PaperReference> buildReferences(List<AiPaperClient.ReferenceItem> referenceItems) {
        List<PaperReference> references = new ArrayList<>();
        for (AiPaperClient.ReferenceItem referenceItem : referenceItems) {
            references.add(PaperReference.create(
                    referenceItem.rawReference(),
                    referenceItem.refTitle(),
                    referenceItem.refAuthors(),
                    referenceItem.refYear()
            ));
        }
        return references;
    }

    private ParseTask loadTask(Long taskId) {
        return parseTaskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException("鏈壘鍒板搴旇В鏋愪换鍔★細" + taskId));
    }

    /**
     * 宸茶棰嗕换鍔＄殑鎵ц鍙傛暟銆?     *
     * @param taskId 浠诲姟涓婚敭
     * @param filePath 鍘熸枃璺緞
     */
    public record TaskExecutionClaim(Long taskId, String filePath) {
    }
}

