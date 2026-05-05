package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

import java.util.List;

/**
 * 寮曠敤鍥捐氨鍝嶅簲銆? *
 * @param centerPaperId 涓績璁烘枃涓婚敭
 * @param nodes 鑺傜偣鍒楄〃
 * @param edges 杈瑰垪琛? */
public record PaperGraphResponse(Long centerPaperId, List<Node> nodes, List<Edge> edges) {

    /**
     * 鍥捐氨鑺傜偣銆?     *
     * @param paperId 璁烘枃涓婚敭
     * @param title 鏍囬
     * @param publicationYear 骞翠唤
     * @param highlighted 鏄惁涓轰腑蹇冭妭鐐?     */
    public record Node(Long paperId, String title, Integer publicationYear, boolean highlighted) {
    }

    /**
     * 鍥捐氨杈广€?     *
     * @param sourcePaperId 婧愯鏂囦富閿?     * @param targetPaperId 鐩爣璁烘枃涓婚敭
     * @param relationType 鍏崇郴绫诲瀷
     * @param confidence 缃俊搴?     */
    public record Edge(Long sourcePaperId, Long targetPaperId, RelationType relationType, Double confidence) {
    }
}

