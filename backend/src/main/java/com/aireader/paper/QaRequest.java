package com.aireader.paper;

import jakarta.validation.constraints.NotBlank;

/**
 * 问答请求。
 *
 * @param paperId 论文主键
 * @param scope 检索范围
 * @param question 用户问题
 */
public record QaRequest(Long paperId, QaScope scope, @NotBlank String question) {
}
