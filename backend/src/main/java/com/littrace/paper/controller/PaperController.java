package com.littrace.paper.controller;

import com.littrace.core.api.ApiResponse;
import com.littrace.core.api.PageResponse;
import com.littrace.paper.domain.*;
import com.littrace.paper.dto.*;
import com.littrace.paper.service.*;

import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 鐠佺儤鏋冪拠璇插晸閹恒儱褰涢妴?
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
     * 閹靛綊鍣烘稉濠佺炊鐠佺儤鏋冮弬鍥︽閵?
     *
     * @param files PDF 閺傚洣娆㈤梿鍡楁値
     * @return 娑撳﹣绱剁紒鎾寸亯
     */
    @PostMapping("/papers/upload")
    public ApiResponse<PaperUploadResponse> uploadPapers(@RequestPart("files") List<MultipartFile> files) {
        return ApiResponse.success("上传成功，解析任务已开始执行", paperCommandService.uploadPapers(files));
    }

    /**
     * 閸掑棝銆夌拠璇插絿鐠佺儤鏋冮崚妤勩€冮妴?
     *
     * @param keyword 閸忔娊鏁拠?
     * @param year 楠炵繝鍞?     * @param page 妞ら潧褰?     * @param size 妞ら潧銇囩亸?
     * @return 鐠佺儤鏋冮崚妤勩€?     */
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
     * 閼惧嘲褰囩拋鐑樻瀮鐠囷附鍎忛妴?
     *
     * @param paperId 鐠佺儤鏋冩稉濠氭暛
     * @return 鐠佺儤鏋冪拠锔藉剰
     */
    @GetMapping("/papers/{paperId}")
    public ApiResponse<PaperDetailResponse> getPaperDetail(@PathVariable Long paperId) {
        return ApiResponse.success(paperQueryService.getPaperDetail(paperId));
    }

    /**
     * 閼惧嘲褰囩拋鐑樻瀮閸ユ崘姘ㄩ妴?
     *
     * @param paperId 鐠佺儤鏋冩稉濠氭暛
     * @return 閸ユ崘姘ㄩ弫鐗堝祦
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
     * 閹笛嗩攽閼煎啫娲块梻顔剧摕閿涘苯鑻熺亸鍡楊嚠鐠囨繆鎯ゆ惔鎾扁偓?
     *
     * @param request 闂傤喚鐡熺拠閿嬬湴
     * @return 闂傤喚鐡熺紒鎾寸亯
     */
    @PostMapping("/qa")
    public ApiResponse<QaResponse> askQuestion(@Valid @RequestBody QaRequest request) {
        return ApiResponse.success(paperQaService.ask(request));
    }

    /**
     * 閸掓鍤梻顔剧摕娴兼俺鐦介崢鍡楀蕉閵?
     *
     * @param paperId 閸欘垶鈧娈戠拋鐑樻瀮娑撳鏁?     * @return 娴兼俺鐦介崚妤勩€?     */
    @GetMapping("/qa/sessions")
    public ApiResponse<List<QaSessionSummaryResponse>> listQaSessions(@RequestParam(required = false) Long paperId) {
        return ApiResponse.success(paperQaService.listSessions(paperId));
    }

    @PostMapping("/qa/sessions")
    public ApiResponse<QaSessionDetailResponse> saveQaSession(@RequestBody QaSessionSaveRequest request) {
        return ApiResponse.success("问答会话已保存", paperQaService.saveSession(request));
    }

    /**
     * 閼惧嘲褰囬崡鏇氶嚋闂傤喚鐡熸导姘崇樈鐠囷附鍎忛妴?
     *
     * @param sessionId 娴兼俺鐦芥稉濠氭暛
     * @return 娴兼俺鐦界拠锔藉剰
     */
    @GetMapping("/qa/sessions/{sessionId}")
    public ApiResponse<QaSessionDetailResponse> getQaSession(@PathVariable Long sessionId) {
        return ApiResponse.success(paperQaService.getSession(sessionId));
    }

    @DeleteMapping("/qa/sessions/{sessionId}")
    public ApiResponse<Void> deleteQaSession(@PathVariable Long sessionId) {
        paperQaService.deleteSession(sessionId);
        return ApiResponse.success("问答会话已删除", null);
    }
}

