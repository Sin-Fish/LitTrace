package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.time.LocalDateTime;

/**
 * 闂傤喚鐡熸导姘崇樈閸掓銆冩い鐟版惙鎼存柣鈧?
 *
 * @param id 娴兼俺鐦芥稉濠氭暛
 * @param paperId 閸忓疇浠堢拋鐑樻瀮娑撳鏁? * @param paperTitle 閸忓疇浠堢拋鐑樻瀮閺嶅洭顣? * @param question 閻劍鍩涢梻顕€顣? * @param scope 闂傤喚鐡熼懠鍐ㄦ纯
 * @param createdAt 閸掓稑缂撻弮鍫曟？
 * @param updatedAt 閺堚偓鏉╂垶娲块弬鐗堟闂?
 */
public record QaSessionSummaryResponse(
        Long id,
        Long paperId,
        String paperTitle,
        String question,
        QaScope scope,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

