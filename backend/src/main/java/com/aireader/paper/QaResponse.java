package com.aireader.paper;

import java.util.List;

/**
 * 问答响应。
 *
 * @param answer 回答内容
 * @param scope 检索范围
 * @param evidences 证据列表
 */
public record QaResponse(String answer, QaScope scope, List<Evidence> evidences) {

    /**
     * 问答证据。
     *
     * @param paperId 论文主键
     * @param paperTitle 论文标题
     * @param sectionTitle 章节标题
     * @param pageNo 页码
     * @param excerpt 证据片段
     * @param score 相关度分值
     */
    public record Evidence(
            Long paperId,
            String paperTitle,
            String sectionTitle,
            Integer pageNo,
            String excerpt,
            double score
    ) {
    }
}
