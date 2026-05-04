package com.aireader.paper;

import com.aireader.core.api.ApiResponse;
import com.aireader.core.api.PageResponse;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.nio.charset.StandardCharsets;

/**
 * 论文读写接口。
 */
@RestController
@RequestMapping("/api")
public class PaperController {

    private final PaperCommandService paperCommandService;
    private final PaperQueryService paperQueryService;
    private final PaperQaService paperQaService;

    public PaperController(
            PaperCommandService paperCommandService,
            PaperQueryService paperQueryService,
            PaperQaService paperQaService
    ) {
        this.paperCommandService = paperCommandService;
        this.paperQueryService = paperQueryService;
        this.paperQaService = paperQaService;
    }

    /**
     * 批量上传论文文件。
     *
     * @param files PDF 文件集合
     * @return 上传结果
     */
    @PostMapping("/papers/upload")
    public ApiResponse<PaperUploadResponse> uploadPapers(@RequestPart("files") List<MultipartFile> files) {
        return ApiResponse.success("上传成功，解析任务已开始执行", paperCommandService.uploadPapers(files));
    }

    /**
     * 分页读取论文列表。
     *
     * @param keyword 关键词
     * @param year 年份
     * @param page 页号
     * @param size 页大小
     * @return 论文列表
     */
    @GetMapping("/papers")
    public ApiResponse<PageResponse<PaperItemResponse>> listPapers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer year,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ApiResponse.success(paperQueryService.listPapers(keyword, year, page, size));
    }

    /**
     * 获取论文详情。
     *
     * @param paperId 论文主键
     * @return 论文详情
     */
    @GetMapping("/papers/{paperId}")
    public ApiResponse<PaperDetailResponse> getPaperDetail(@PathVariable Long paperId) {
        return ApiResponse.success(paperQueryService.getPaperDetail(paperId));
    }

    /**
     * 获取论文图谱。
     *
     * @param paperId 论文主键
     * @return 图谱数据
     */
    @GetMapping("/papers/{paperId}/graph")
    public ApiResponse<PaperGraphResponse> getPaperGraph(@PathVariable Long paperId) {
        return ApiResponse.success(paperQueryService.getPaperGraph(paperId));
    }

    /**
     * Preview the original PDF file inline in the browser.
     *
     * @param paperId paper id
     * @return PDF resource response
     */
    @GetMapping("/papers/{paperId}/file")
    public ResponseEntity<Resource> previewPaperFile(@PathVariable Long paperId) {
        PaperFileDescriptor fileDescriptor = paperQueryService.getPaperFile(paperId);
        Resource resource = new FileSystemResource(fileDescriptor.filePath());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(fileDescriptor.originalFileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(resource);
    }

    /**
     * 执行范围问答。
     *
     * @param request 问答请求
     * @return 问答结果
     */
    @PostMapping("/qa")
    public ApiResponse<QaResponse> askQuestion(@Valid @org.springframework.web.bind.annotation.RequestBody QaRequest request) {
        return ApiResponse.success(paperQaService.ask(request));
    }
}
