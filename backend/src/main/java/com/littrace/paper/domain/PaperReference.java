package com.littrace.paper.domain;

import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.dto.UpdatePaperRequest;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * 璁烘枃鍙傝€冩枃鐚疄浣撱€? */
@Entity
@Table(name = "paper_reference")
public class PaperReference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paper_id", nullable = false)
    private Paper paper;

    @Column(name = "raw_reference", nullable = false, columnDefinition = "TEXT")
    private String rawReference;

    @Column(name = "ref_title", length = 500)
    private String refTitle;

    @Column(name = "ref_authors", length = 500)
    private String refAuthors;

    @Column(name = "ref_year")
    private Integer refYear;

    @Column(name = "matched_paper_id")
    private Long matchedPaperId;

    @Column(name = "match_score")
    private Double matchScore;

    protected PaperReference() {
    }

    private PaperReference(String rawReference, String refTitle, String refAuthors, Integer refYear) {
        this.rawReference = rawReference;
        this.refTitle = refTitle;
        this.refAuthors = refAuthors;
        this.refYear = refYear;
    }

    /**
     * 鍒涘缓鍙傝€冩枃鐚褰曘€?     *
     * @param rawReference 鍘熷瀛楃涓?     * @param refTitle 鎻愬彇鏍囬
     * @param refAuthors 鎻愬彇浣滆€?     * @param refYear 鎻愬彇骞翠唤
     * @return 鍙傝€冩枃鐚疄浣?     */
    public static PaperReference create(String rawReference, String refTitle, String refAuthors, Integer refYear) {
        return new PaperReference(rawReference, refTitle, refAuthors, refYear);
    }

    /**
     * 缁戝畾鎵€灞炶鏂囥€?     *
     * @param paper 鎵€灞炶鏂?     */
    public void attachTo(Paper paper) {
        this.paper = paper;
    }

    /**
     * 鏇存柊鍖归厤缁撴灉銆?     *
     * @param matchedPaperId 鍖归厤鍒扮殑璁烘枃涓婚敭
     * @param matchScore 鍖归厤鍒嗗€?     */
    public void updateMatch(Long matchedPaperId, Double matchScore) {
        this.matchedPaperId = matchedPaperId;
        this.matchScore = matchScore;
    }

    /**
     * 鑾峰彇涓婚敭銆?     *
     * @return 涓婚敭
     */
    public Long getId() {
        return id;
    }

    /**
     * 鑾峰彇鎵€灞炶鏂囥€?     *
     * @return 鎵€灞炶鏂?     */
    public Paper getPaper() {
        return paper;
    }

    /**
     * 鑾峰彇鍘熷鍙傝€冩枃鐚瓧绗︿覆銆?     *
     * @return 鍘熷瀛楃涓?     */
    public String getRawReference() {
        return rawReference;
    }

    /**
     * 鑾峰彇鎻愬彇鍑虹殑鏍囬銆?     *
     * @return 鏍囬
     */
    public String getRefTitle() {
        return refTitle;
    }

    /**
     * 鑾峰彇鎻愬彇鍑虹殑浣滆€呫€?     *
     * @return 浣滆€?     */
    public String getRefAuthors() {
        return refAuthors;
    }

    /**
     * 鑾峰彇鎻愬彇鍑虹殑骞翠唤銆?     *
     * @return 骞翠唤
     */
    public Integer getRefYear() {
        return refYear;
    }

    /**
     * 鑾峰彇鍖归厤鍒扮殑璁烘枃涓婚敭銆?     *
     * @return 璁烘枃涓婚敭
     */
    public Long getMatchedPaperId() {
        return matchedPaperId;
    }

    /**
     * 鑾峰彇鍖归厤鍒嗗€笺€?     *
     * @return 鍖归厤鍒嗗€?     */
    public Double getMatchScore() {
        return matchScore;
    }
}

