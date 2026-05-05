package com.littrace.paper.domain;

import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.dto.UpdatePaperRequest;

/**
 * 璁烘枃瑙ｆ瀽鐘舵€併€? */
public enum ParseStatus {
    PENDING,
    PROCESSING,
    READY,
    FAILED
}

