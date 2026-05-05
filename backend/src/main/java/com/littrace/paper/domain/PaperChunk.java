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
 * 璁烘枃鏂囨湰鍒囩墖瀹炰綋銆? */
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

    @Column(name = "chunk_text", nullable = false, columnDefinition = "TEXT")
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
     * 鍒涘缓鏂囨湰鍒囩墖銆?     *
     * @param sectionTitle 绔犺妭鏍囬
     * @param pageNo 椤电爜
     * @param chunkText 鍒囩墖鏂囨湰
     * @param embeddingId 鍚戦噺绱㈠紩閿?     * @param sortIndex 鎺掑簭浣嶇疆
     * @return 鍒囩墖瀹炰綋
     */
    public static PaperChunk create(String sectionTitle, Integer pageNo, String chunkText, String embeddingId, Integer sortIndex) {
        return new PaperChunk(sectionTitle, pageNo, chunkText, embeddingId, sortIndex);
    }

    /**
     * 缁戝畾鎵€灞炶鏂囥€?     *
     * @param paper 鎵€灞炶鏂?     */
    public void attachTo(Paper paper) {
        this.paper = paper;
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
     * 鑾峰彇绔犺妭鏍囬銆?     *
     * @return 绔犺妭鏍囬
     */
    public String getSectionTitle() {
        return sectionTitle;
    }

    /**
     * 鑾峰彇椤电爜銆?     *
     * @return 椤电爜
     */
    public Integer getPageNo() {
        return pageNo;
    }

    /**
     * 鑾峰彇鏂囨湰鍐呭銆?     *
     * @return 鏂囨湰鍐呭
     */
    public String getChunkText() {
        return chunkText;
    }

    /**
     * 鑾峰彇鍚戦噺閿€?     *
     * @return 鍚戦噺閿?     */
    public String getEmbeddingId() {
        return embeddingId;
    }

    /**
     * 鑾峰彇鎺掑簭搴忓彿銆?     *
     * @return 鎺掑簭搴忓彿
     */
    public Integer getSortIndex() {
        return sortIndex;
    }
}

