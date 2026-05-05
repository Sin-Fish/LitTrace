package com.littrace.paper.domain;

import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.dto.UpdatePaperRequest;

/**
 * 瑙ｆ瀽浠诲姟鎵ц鐘舵€併€? */
public enum TaskStatus {
    PENDING,
    PROCESSING,
    PAUSED,
    SUCCESS,
    FAILED
}

