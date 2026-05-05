package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.util.List;

/**
 * 鎵归噺涓婁紶鍝嶅簲銆? *
 * @param uploadedCount 涓婁紶鏂囦欢鏁伴噺
 * @param paperIds 鏂板缓璁烘枃涓婚敭鍒楄〃
 * @param taskIds 鏂板缓浠诲姟涓婚敭鍒楄〃
 */
public record PaperUploadResponse(int uploadedCount, List<Long> paperIds, List<Long> taskIds) {
}

