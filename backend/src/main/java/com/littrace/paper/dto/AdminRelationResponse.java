package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

/**
 * 缁狅紕鎮婄粩顖氬彠缁鍨悰銊ユ惙鎼存柣鈧?
 *
 * @param id 閸忓磭閮存稉濠氭暛
 * @param sourcePaperId 濠ф劘顔戦弬鍥﹀瘜闁?
 * @param sourcePaperTitle 濠ф劘顔戦弬鍥ㄧ垼妫?
 * @param targetPaperId 閻╊喗鐖ｇ拋鐑樻瀮娑撳鏁? * @param targetPaperTitle 閻╊喗鐖ｇ拋鐑樻瀮閺嶅洭顣? * @param relationType 閸忓磭閮寸猾璇茬€? * @param confidence 缂冾喕淇婃惔?
 * @param evidence 鐠囦焦宓侀弬鍥ㄦ拱
 */
public record AdminRelationResponse(
        Long id,
        Long sourcePaperId,
        String sourcePaperTitle,
        Long targetPaperId,
        String targetPaperTitle,
        RelationType relationType,
        Double confidence,
        String evidence
) {
}

