package com.aireader.paper;

import com.aireader.core.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles write-side paper operations.
 */
@Service
public class PaperCommandService {

    private final PaperRepository paperRepository;
    private final ParseTaskRepository parseTaskRepository;
    private final PaperStorageService paperStorageService;
    private final PaperParsingWorker paperParsingWorker;
    private final PaperRelationService paperRelationService;
    private final PaperQueryService paperQueryService;

    public PaperCommandService(
            PaperRepository paperRepository,
            ParseTaskRepository parseTaskRepository,
            PaperStorageService paperStorageService,
            PaperParsingWorker paperParsingWorker,
            PaperRelationService paperRelationService,
            PaperQueryService paperQueryService
    ) {
        this.paperRepository = paperRepository;
        this.parseTaskRepository = parseTaskRepository;
        this.paperStorageService = paperStorageService;
        this.paperParsingWorker = paperParsingWorker;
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

        for (MultipartFile file : files) {
            PaperStorageService.StoredPaperFile storedFile = paperStorageService.store(file);
            Paper paper = paperRepository.saveAndFlush(
                    Paper.create(storedFile.originalFileName(), storedFile.filePath().toString())
            );
            ParseTask parseTask = parseTaskRepository.saveAndFlush(ParseTask.create(paper));
            paperIds.add(paper.getId());
            taskIds.add(parseTask.getId());
            paperParsingWorker.processTask(parseTask.getId());
        }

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
     * Reset a failed task and trigger parsing again.
     *
     * @param taskId task id
     */
    @Transactional
    public void retryTask(Long taskId) {
        ParseTask parseTask = parseTaskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException("未找到对应解析任务"));
        parseTask.resetForRetry();
        parseTask.getPaper().markQueued();
        paperParsingWorker.processTask(taskId);
    }
}
