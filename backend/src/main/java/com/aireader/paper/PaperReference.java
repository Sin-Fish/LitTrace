package com.aireader.paper;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * 论文参考文献实体。
 */
@Entity
@Table(name = "paper_reference")
public class PaperReference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paper_id", nullable = false)
    private Paper paper;

    @Lob
    @Column(name = "raw_reference", nullable = false)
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
     * 创建参考文献记录。
     *
     * @param rawReference 原始字符串
     * @param refTitle 提取标题
     * @param refAuthors 提取作者
     * @param refYear 提取年份
     * @return 参考文献实体
     */
    public static PaperReference create(String rawReference, String refTitle, String refAuthors, Integer refYear) {
        return new PaperReference(rawReference, refTitle, refAuthors, refYear);
    }

    /**
     * 绑定所属论文。
     *
     * @param paper 所属论文
     */
    public void attachTo(Paper paper) {
        this.paper = paper;
    }

    /**
     * 更新匹配结果。
     *
     * @param matchedPaperId 匹配到的论文主键
     * @param matchScore 匹配分值
     */
    public void updateMatch(Long matchedPaperId, Double matchScore) {
        this.matchedPaperId = matchedPaperId;
        this.matchScore = matchScore;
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
     * 获取所属论文。
     *
     * @return 所属论文
     */
    public Paper getPaper() {
        return paper;
    }

    /**
     * 获取原始参考文献字符串。
     *
     * @return 原始字符串
     */
    public String getRawReference() {
        return rawReference;
    }

    /**
     * 获取提取出的标题。
     *
     * @return 标题
     */
    public String getRefTitle() {
        return refTitle;
    }

    /**
     * 获取提取出的作者。
     *
     * @return 作者
     */
    public String getRefAuthors() {
        return refAuthors;
    }

    /**
     * 获取提取出的年份。
     *
     * @return 年份
     */
    public Integer getRefYear() {
        return refYear;
    }

    /**
     * 获取匹配到的论文主键。
     *
     * @return 论文主键
     */
    public Long getMatchedPaperId() {
        return matchedPaperId;
    }

    /**
     * 获取匹配分值。
     *
     * @return 匹配分值
     */
    public Double getMatchScore() {
        return matchScore;
    }
}
