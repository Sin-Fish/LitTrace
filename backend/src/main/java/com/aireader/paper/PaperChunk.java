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
 * 论文文本切片实体。
 */
@Entity
@Table(name = "paper_chunk")
public class PaperChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paper_id", nullable = false)
    private Paper paper;

    @Column(name = "section_title", length = 255)
    private String sectionTitle;

    @Column(name = "page_no")
    private Integer pageNo;

    @Lob
    @Column(name = "chunk_text", nullable = false)
    private String chunkText;

    @Column(name = "embedding_id", length = 120)
    private String embeddingId;

    @Column(name = "sort_index", nullable = false)
    private Integer sortIndex;

    protected PaperChunk() {
    }

    private PaperChunk(String sectionTitle, Integer pageNo, String chunkText, String embeddingId, Integer sortIndex) {
        this.sectionTitle = sectionTitle;
        this.pageNo = pageNo;
        this.chunkText = chunkText;
        this.embeddingId = embeddingId;
        this.sortIndex = sortIndex;
    }

    /**
     * 创建文本切片。
     *
     * @param sectionTitle 章节标题
     * @param pageNo 页码
     * @param chunkText 切片文本
     * @param embeddingId 向量索引键
     * @param sortIndex 排序位置
     * @return 切片实体
     */
    public static PaperChunk create(String sectionTitle, Integer pageNo, String chunkText, String embeddingId, Integer sortIndex) {
        return new PaperChunk(sectionTitle, pageNo, chunkText, embeddingId, sortIndex);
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
     * 获取章节标题。
     *
     * @return 章节标题
     */
    public String getSectionTitle() {
        return sectionTitle;
    }

    /**
     * 获取页码。
     *
     * @return 页码
     */
    public Integer getPageNo() {
        return pageNo;
    }

    /**
     * 获取文本内容。
     *
     * @return 文本内容
     */
    public String getChunkText() {
        return chunkText;
    }

    /**
     * 获取向量键。
     *
     * @return 向量键
     */
    public String getEmbeddingId() {
        return embeddingId;
    }

    /**
     * 获取排序序号。
     *
     * @return 排序序号
     */
    public Integer getSortIndex() {
        return sortIndex;
    }
}
