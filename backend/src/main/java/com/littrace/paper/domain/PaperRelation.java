package com.littrace.paper.domain;

import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.dto.UpdatePaperRequest;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * 璁烘枃鍏崇郴瀹炰綋銆? */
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

    @Column(columnDefinition = "TEXT")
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
     * 鍒涘缓璁烘枃鍏崇郴銆?     *
     * @param sourcePaper 婧愯鏂?     * @param targetPaper 鐩爣璁烘枃
     * @param relationType 鍏崇郴绫诲瀷
     * @param confidence 缃俊搴?     * @param evidence 璇佹嵁鏂囨湰
     * @return 鍏崇郴瀹炰綋
     */
    public static PaperRelation create(Paper sourcePaper, Paper targetPaper, RelationType relationType, Double confidence, String evidence) {
        return new PaperRelation(sourcePaper, targetPaper, relationType, confidence, evidence);
    }

    /**
     * 鑾峰彇涓婚敭銆?     *
     * @return 涓婚敭
     */
    public Long getId() {
        return id;
    }

    /**
     * 鑾峰彇婧愯鏂囥€?     *
     * @return 婧愯鏂?     */
    public Paper getSourcePaper() {
        return sourcePaper;
    }

    /**
     * 鑾峰彇鐩爣璁烘枃銆?     *
     * @return 鐩爣璁烘枃
     */
    public Paper getTargetPaper() {
        return targetPaper;
    }

    /**
     * 鑾峰彇鍏崇郴绫诲瀷銆?     *
     * @return 鍏崇郴绫诲瀷
     */
    public RelationType getRelationType() {
        return relationType;
    }

    /**
     * 鑾峰彇缃俊搴︺€?     *
     * @return 缃俊搴?     */
    public Double getConfidence() {
        return confidence;
    }

    /**
     * 鑾峰彇璇佹嵁鏂囨湰銆?     *
     * @return 璇佹嵁鏂囨湰
     */
    public String getEvidence() {
        return evidence;
    }
}

