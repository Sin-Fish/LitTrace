package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 闂傤喚鐡熸导姘崇樈鐠囷附鍎忛崫宥呯安閵?
 *
 * @param id 娴兼俺鐦芥稉濠氭暛
 * @param paperId 閸忓疇浠堢拋鐑樻瀮娑撳鏁? * @param paperTitle 閸忓疇浠堢拋鐑樻瀮閺嶅洭顣? * @param question 閻劍鍩涢梻顕€顣? * @param answer AI 閸ョ偟鐡? * @param scope 闂傤喚鐡熼懠鍐ㄦ纯
 * @param createdAt 閸掓稑缂撻弮鍫曟？
 * @param updatedAt 閺堚偓鏉╂垶娲块弬鐗堟闂?
 * @param evidences 鐠囦焦宓侀崚妤勩€? */
public record QaSessionDetailResponse(
        Long id,
        Long paperId,
        String paperTitle,
        String question,
        String answer,
        QaScope scope,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<Evidence> evidences
) {

    /**
     * 娴兼俺鐦界拠浣瑰祦閸濆秴绨查妴?
     *
     * @param id 鐠囦焦宓佹稉濠氭暛
     * @param paperId 鐠佺儤鏋冩稉濠氭暛
     * @param paperTitle 鐠佺儤鏋冮弽鍥暯
     * @param chunkId 閸掑洨澧栨稉濠氭暛
     * @param sectionTitle 缁旂姾濡弽鍥暯
     * @param pageNo 妞ょ數鐖?     * @param relationPath 閸忓磭閮寸捄顖氱窞
     * @param quoteText 鐠囦焦宓佸鏇犳暏
     * @param score 閻╃鍙ф惔锕€鍨庨崐?
     */
    public record Evidence(
            Long id,
            Long paperId,
            String paperTitle,
            Long chunkId,
            String sectionTitle,
            Integer pageNo,
            String relationPath,
            String quoteText,
            Double score
    ) {
    }
}

