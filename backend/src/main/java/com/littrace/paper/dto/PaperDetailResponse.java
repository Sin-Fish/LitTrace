package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 璁烘枃璇︽儏鍝嶅簲銆? *
 * @param id 璁烘枃涓婚敭
 * @param title 鏍囬
 * @param authors 浣滆€? * @param publicationYear 骞翠唤
 * @param venue 杞戒綋
 * @param abstractText 鍘熷鎽樿
 * @param aiSummary AI 闃呰鎽樿
 * @param summaryProblem 鐮旂┒闂
 * @param summaryMethod 鏍稿績鏂规硶
 * @param summaryConclusion 涓昏缁撹
 * @param summaryValue 闃呰浠峰€? * @param keywords 鍏抽敭瀛楀垪琛? * @param parseStatus 瑙ｆ瀽鐘舵€? * @param originalFileName 鍘熸枃浠跺悕
 * @param filePath 鏂囦欢璺緞
 * @param chunkCount 鍒囩墖鏁伴噺
 * @param outboundCitationCount 鍑鸿竟鏁伴噺
 * @param inboundCitationCount 鍏ヨ竟鏁伴噺
 * @param references 鍙傝€冩枃鐚? * @param latestTask 鏈€杩戜换鍔? * @param updatedAt 鏇存柊鏃堕棿
 */
public record PaperDetailResponse(
        Long id,
        String title,
        String authors,
        Integer publicationYear,
        String venue,
        String abstractText,
        String aiSummary,
        String summaryProblem,
        String summaryMethod,
        String summaryConclusion,
        String summaryValue,
        List<String> keywords,
        ParseStatus parseStatus,
        String originalFileName,
        String filePath,
        int chunkCount,
        long outboundCitationCount,
        long inboundCitationCount,
        List<PaperReferenceResponse> references,
        ParseTaskResponse latestTask,
        LocalDateTime updatedAt
) {
}

