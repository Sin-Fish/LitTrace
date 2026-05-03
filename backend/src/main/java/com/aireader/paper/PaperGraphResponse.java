package com.aireader.paper;

import java.util.List;

/**
 * 引用图谱响应。
 *
 * @param centerPaperId 中心论文主键
 * @param nodes 节点列表
 * @param edges 边列表
 */
public record PaperGraphResponse(Long centerPaperId, List<Node> nodes, List<Edge> edges) {

    /**
     * 图谱节点。
     *
     * @param paperId 论文主键
     * @param title 标题
     * @param publicationYear 年份
     * @param highlighted 是否为中心节点
     */
    public record Node(Long paperId, String title, Integer publicationYear, boolean highlighted) {
    }

    /**
     * 图谱边。
     *
     * @param sourcePaperId 源论文主键
     * @param targetPaperId 目标论文主键
     * @param relationType 关系类型
     * @param confidence 置信度
     */
    public record Edge(Long sourcePaperId, Long targetPaperId, RelationType relationType, Double confidence) {
    }
}
