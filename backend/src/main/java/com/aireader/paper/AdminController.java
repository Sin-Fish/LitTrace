package com.aireader.paper;

import com.aireader.core.api.ApiResponse;
import com.aireader.core.api.PageResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端接口。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final PaperQueryService paperQueryService;
    private final PaperCommandService paperCommandService;

    public AdminController(PaperQueryService paperQueryService, PaperCommandService paperCommandService) {
        this.paperQueryService = paperQueryService;
        this.paperCommandService = paperCommandService;
    }

    /**
     * 分页读取解析任务。
     *
     * @param page 页号
     * @param size 页大小
     * @return 任务分页
     */
    @GetMapping("/tasks")
    public ApiResponse<PageResponse<ParseTaskResponse>> listTasks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.success(paperQueryService.listTasks(page, size));
    }

    /**
     * 将排队中的任务前置。
     *
     * @param taskId 任务主键
     * @return 空响应
     */
    @PostMapping("/tasks/{taskId}/front")
    public ApiResponse<Void> moveTaskToFront(@PathVariable Long taskId) {
        paperCommandService.moveTaskToFront(taskId);
        return ApiResponse.success("任务已前置", null);
    }

    /**
     * 暂停排队中的任务。
     *
     * @param taskId 任务主键
     * @return 空响应
     */
    @PostMapping("/tasks/{taskId}/pause")
    public ApiResponse<Void> pauseTask(@PathVariable Long taskId) {
        paperCommandService.pauseTask(taskId);
        return ApiResponse.success("任务已暂停", null);
    }

    /**
     * 恢复暂停中的任务。
     *
     * @param taskId 任务主键
     * @return 空响应
     */
    @PostMapping("/tasks/{taskId}/resume")
    public ApiResponse<Void> resumeTask(@PathVariable Long taskId) {
        paperCommandService.resumeTask(taskId);
        return ApiResponse.success("任务已恢复并重新进入队列", null);
    }

    /**
     * 重试解析任务。
     *
     * @param taskId 任务主键
     * @return 空响应
     */
    @PostMapping("/tasks/{taskId}/retry")
    public ApiResponse<Void> retryTask(@PathVariable Long taskId) {
        paperCommandService.retryTask(taskId);
        return ApiResponse.success("任务已重新入队", null);
    }

    /**
     * 删除一个任务。
     *
     * @param taskId 任务主键
     * @return 空响应
     */
    @DeleteMapping("/tasks/{taskId}")
    public ApiResponse<Void> deleteTask(@PathVariable Long taskId) {
        paperCommandService.deleteTask(taskId);
        return ApiResponse.success("任务已删除", null);
    }

    /**
     * 修正论文元数据。
     *
     * @param paperId 论文主键
     * @param request 修正请求
     * @return 更新后的论文详情
     */
    @PutMapping("/papers/{paperId}")
    public ApiResponse<PaperDetailResponse> updatePaper(@PathVariable Long paperId, @RequestBody UpdatePaperRequest request) {
        return ApiResponse.success("论文信息已更新", paperCommandService.updatePaper(paperId, request));
    }
}
