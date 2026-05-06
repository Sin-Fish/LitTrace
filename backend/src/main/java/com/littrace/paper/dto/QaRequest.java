package com.littrace.paper.dto;

import com.littrace.paper.domain.QaScope;

import jakarta.validation.constraints.NotBlank;

public record QaRequest(
        Long sessionId,
        Long paperId,
        QaScope scope,
        @NotBlank String question
) {
}
