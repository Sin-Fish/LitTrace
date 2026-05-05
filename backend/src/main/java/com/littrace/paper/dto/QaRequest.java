package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import jakarta.validation.constraints.NotBlank;

/**
 * 闂瓟璇锋眰銆? *
 * @param paperId 璁烘枃涓婚敭
 * @param scope 妫€绱㈣寖鍥? * @param question 鐢ㄦ埛闂
 */
public record QaRequest(Long paperId, QaScope scope, @NotBlank String question) {
}

