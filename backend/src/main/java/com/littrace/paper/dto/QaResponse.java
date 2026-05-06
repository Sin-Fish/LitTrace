package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.util.List;

/**
 * 闂瓟鍝嶅簲銆? *
 * @param answer 鍥炵瓟鍐呭
 * @param scope 妫€绱㈣寖鍥? * @param evidences 璇佹嵁鍒楄〃
 */
public record QaResponse(Long sessionId, String answer, QaScope scope, List<Evidence> evidences) {

    /**
     * 闂瓟璇佹嵁銆?     *
     * @param paperId 璁烘枃涓婚敭
     * @param paperTitle 璁烘枃鏍囬
     * @param sectionTitle 绔犺妭鏍囬
     * @param pageNo 椤电爜
     * @param excerpt 璇佹嵁鐗囨
     * @param score 鐩稿叧搴﹀垎鍊?     */
    public record Evidence(
            Long paperId,
            String paperTitle,
            String sectionTitle,
            Integer pageNo,
            String excerpt,
            double score
    ) {
    }
}

