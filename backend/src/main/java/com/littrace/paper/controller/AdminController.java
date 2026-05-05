package com.littrace.paper.controller;

import com.littrace.core.api.ApiResponse;
import com.littrace.core.api.PageResponse;
import com.littrace.paper.dto.*;
import com.littrace.paper.service.*;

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
 * 缁狅紕鎮婄粩顖涘复閸欙絻鈧?
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final PaperQueryService paperQueryService;
    private final PaperCommandService paperCommandService;
    private final PaperRelationService paperRelationService;

    public AdminController(
            PaperQueryService paperQueryService,
            PaperCommandService paperCommandService,
            PaperRelationService paperRelationService
    ) {
        this.paperQueryService = paperQueryService;
        this.paperCommandService = paperCommandService;
        this.paperRelationService = paperRelationService;
    }

    /**
     * 閸掑棝銆夌拠璇插絿鐟欙絾鐎芥禒璇插閵?
     *
     * @param page 妞ら潧褰?     * @param size 妞ら潧銇囩亸?
     * @return 娴犺濮熼崚鍡涖€?     */
    @GetMapping("/tasks")
    public ApiResponse<PageResponse<ParseTaskResponse>> listTasks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.success(paperQueryService.listTasks(page, size));
    }

    /**
     * 鐏忓棙甯撻梼鐔惰厬閻ㄥ嫪鎹㈤崝鈥冲缂冾喓鈧?
     *
     * @param taskId 娴犺濮熸稉濠氭暛
     * @return 缁屽搫鎼锋惔?
     */
    @PostMapping("/tasks/{taskId}/front")
    public ApiResponse<Void> moveTaskToFront(@PathVariable Long taskId) {
        paperCommandService.moveTaskToFront(taskId);
        return ApiResponse.success("任务已前置", null);
    }

    /**
     * 閺嗗倸浠犻幒鎺楁Е娑擃厾娈戞禒璇插閵?
     *
     * @param taskId 娴犺濮熸稉濠氭暛
     * @return 缁屽搫鎼锋惔?
     */
    @PostMapping("/tasks/{taskId}/pause")
    public ApiResponse<Void> pauseTask(@PathVariable Long taskId) {
        paperCommandService.pauseTask(taskId);
        return ApiResponse.success("任务已暂停", null);
    }

    /**
     * 閹垹顦查弳鍌氫粻娑擃厾娈戞禒璇插閵?
     *
     * @param taskId 娴犺濮熸稉濠氭暛
     * @return 缁屽搫鎼锋惔?
     */
    @PostMapping("/tasks/{taskId}/resume")
    public ApiResponse<Void> resumeTask(@PathVariable Long taskId) {
        paperCommandService.resumeTask(taskId);
        return ApiResponse.success("浠诲姟宸叉仮澶嶅苟閲嶆柊杩涘叆闃熷垪", null);
    }

    /**
     * 闁插秷鐦憴锝嗙€芥禒璇插閵?
     *
     * @param taskId 娴犺濮熸稉濠氭暛
     * @return 缁屽搫鎼锋惔?
     */
    @PostMapping("/tasks/{taskId}/retry")
    public ApiResponse<Void> retryTask(@PathVariable Long taskId) {
        paperCommandService.retryTask(taskId);
        return ApiResponse.success("任务已重新入队", null);
    }

    /**
     * 閸掔娀娅庢稉鈧稉顏冩崲閸斅扳偓?
     *
     * @param taskId 娴犺濮熸稉濠氭暛
     * @return 缁屽搫鎼锋惔?
     */
    @DeleteMapping("/tasks/{taskId}")
    public ApiResponse<Void> deleteTask(@PathVariable Long taskId) {
        paperCommandService.deleteTask(taskId);
        return ApiResponse.success("任务已删除", null);
    }

    /**
     * 娣囶喗顒滅拋鐑樻瀮閸忓啯鏆熼幑顔衡偓?
     *
     * @param paperId 鐠佺儤鏋冩稉濠氭暛
     * @param request 娣囶喗顒滅拠閿嬬湴
     * @return 閺囧瓨鏌婇崥搴ｆ畱鐠佺儤鏋冪拠锔藉剰
     */
    @PutMapping("/papers/{paperId}")
    public ApiResponse<PaperDetailResponse> updatePaper(@PathVariable Long paperId, @RequestBody UpdatePaperRequest request) {
        return ApiResponse.success("论文信息已更新", paperCommandService.updatePaper(paperId, request));
    }

    /**
     * 閸掑棝銆夌拠璇插絿閸忋劌绨遍崗宕囬兇閸掓銆冮妴?
     *
     * @param paperId 閸欘垶鈧娈戠拋鐑樻瀮娑撳鏁?     * @param page 妞ら潧褰?     * @param size 妞ら潧銇囩亸?
     * @return 閸忓磭閮撮崚鍡涖€?     */
    @GetMapping("/relations")
    public ApiResponse<PageResponse<AdminRelationResponse>> listRelations(
            @RequestParam(required = false) Long paperId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ApiResponse.success(paperQueryService.listRelations(paperId, page, size));
    }

    /**
     * 闁插秴缂撻崗銊ョ氨瀵洜鏁ら崗宕囬兇閵?
     *
     * @return 缁屽搫鎼锋惔?
     */
    @PostMapping("/relations/rebuild")
    public ApiResponse<Void> rebuildRelations() {
        paperRelationService.rebuildAllRelations();
        return ApiResponse.success("关系图谱已重建", null);
    }
}

