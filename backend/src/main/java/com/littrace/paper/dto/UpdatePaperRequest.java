package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.util.List;

/**
 * 绠＄悊绔鏂囦慨姝ｈ姹傘€? *
 * @param title 鏍囬
 * @param authors 浣滆€? * @param publicationYear 骞翠唤
 * @param venue 杞戒綋
 * @param abstractText 鍘熷鎽樿
 * @param aiSummary AI 鎽樿
 * @param summaryProblem 鐮旂┒闂
 * @param summaryMethod 鏍稿績鏂规硶
 * @param summaryConclusion 涓昏缁撹
 * @param summaryValue 闃呰浠峰€? * @param keywords 鍏抽敭瀛楀垪琛? */
public record UpdatePaperRequest(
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
        List<String> keywords
) {
}

