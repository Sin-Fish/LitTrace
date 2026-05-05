package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.time.LocalDateTime;

/**
 * 閹恒劏宕橀崐娆撯偓澶庮啈閺傚洤鎼锋惔鏂烩偓?
 *
 * @param id 鐠佹澘缍嶆稉濠氭暛
 * @param title 閺嶅洭顣? * @param authors 娴ｆ粏鈧?
 * @param year 楠炵繝鍞? * @param abstractText 閹芥顩? * @param url 婢舵牠鍎撮柧鐐复
 * @param source 閺夈儲绨拠瀛樻
 * @param status 瑜版挸澧犻悩鑸碘偓?
 * @param createdAt 閸掓稑缂撻弮鍫曟？
 */
public record ExternalPaperResponse(
        Long id,
        String title,
        String authors,
        Integer year,
        String abstractText,
        String url,
        String source,
        ExternalPaperStatus status,
        LocalDateTime createdAt
) {
}

