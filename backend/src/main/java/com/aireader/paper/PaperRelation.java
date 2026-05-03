package com.aireader.paper;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * 论文关系实体。
 */
@Entity
@Table(name = "paper_relation")
public class PaperRelation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_paper_id", nullable = false)
    private Paper sourcePaper;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_paper_id", nullable = false)
    private Paper targetPaper;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation_type", nullable = false, length = 32)
    private RelationType relationType;

    @Column(nullable = false)
    private Double confidence;

    @Lob
    private String evidence;

    protected PaperRelation() {
    }

    private PaperRelation(Paper sourcePaper, Paper targetPaper, RelationType relationType, Double confidence, String evidence) {
        this.sourcePaper = sourcePaper;
        this.targetPaper = targetPaper;
        this.relationType = relationType;
        this.confidence = confidence;
        this.evidence = evidence;
    }

    /**
     * 创建论文关系。
     *
     * @param sourcePaper 源论文
     * @param targetPaper 目标论文
     * @param relationType 关系类型
     * @param confidence 置信度
     * @param evidence 证据文本
     * @return 关系实体
     */
    public static PaperRelation create(Paper sourcePaper, Paper targetPaper, RelationType relationType, Double confidence, String evidence) {
        return new PaperRelation(sourcePaper, targetPaper, relationType, confidence, evidence);
    }

    /**
     * 获取主键。
     *
     * @return 主键
     */
    public Long getId() {
        return id;
    }

    /**
     * 获取源论文。
     *
     * @return 源论文
     */
    public Paper getSourcePaper() {
        return sourcePaper;
    }

    /**
     * 获取目标论文。
     *
     * @return 目标论文
     */
    public Paper getTargetPaper() {
        return targetPaper;
    }

    /**
     * 获取关系类型。
     *
     * @return 关系类型
     */
    public RelationType getRelationType() {
        return relationType;
    }

    /**
     * 获取置信度。
     *
     * @return 置信度
     */
    public Double getConfidence() {
        return confidence;
    }

    /**
     * 获取证据文本。
     *
     * @return 证据文本
     */
    public String getEvidence() {
        return evidence;
    }
}
