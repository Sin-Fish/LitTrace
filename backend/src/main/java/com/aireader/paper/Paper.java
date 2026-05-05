package com.aireader.paper;

import com.aireader.core.util.TextNormalizer;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.springframework.util.StringUtils;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 论文主表实体。
 */
@Entity
@Table(name = "paper")
public class Paper {

    private static final int TITLE_MAX_LENGTH = 300;
    private static final int AUTHORS_MAX_LENGTH = 500;
    private static final int VENUE_MAX_LENGTH = 255;
    private static final int KEYWORDS_MAX_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(nullable = false, length = 500)
    private String authors;

    @Column(name = "publication_year")
    private Integer publicationYear;

    @Column(length = 255)
    private String venue;

    @Column(name = "abstract_text", columnDefinition = "TEXT")
    private String abstractText;

    @Column(name = "ai_summary", columnDefinition = "TEXT")
    private String aiSummary;

    @Column(name = "summary_problem", columnDefinition = "TEXT")
    private String summaryProblem;

    @Column(name = "summary_method", columnDefinition = "TEXT")
    private String summaryMethod;

    @Column(name = "summary_conclusion", columnDefinition = "TEXT")
    private String summaryConclusion;

    @Column(name = "summary_value", columnDefinition = "TEXT")
    private String summaryValue;

    @Column(length = 500)
    private String keywords;

    @Column(name = "original_file_name", nullable = false, length = 260)
    private String originalFileName;

    @Column(name = "file_path", nullable = false, unique = true, length = 1024)
    private String filePath;

    @Enumerated(EnumType.STRING)
    @Column(name = "parse_status", nullable = false, length = 32)
    private ParseStatus parseStatus;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "paper", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<PaperChunk> chunks = new ArrayList<>();

    @OneToMany(mappedBy = "paper", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<PaperReference> references = new ArrayList<>();

    protected Paper() {
    }

    private Paper(String originalFileName, String filePath) {
        this.title = trimToLength(deriveTitleFromFileName(originalFileName), TITLE_MAX_LENGTH);
        this.authors = "";
        this.originalFileName = originalFileName;
        this.filePath = filePath;
        this.parseStatus = ParseStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    /**
     * 创建新的论文占位记录。
     *
     * @param originalFileName 原始文件名
     * @param filePath 物理文件路径
     * @return 论文实体
     */
    public static Paper create(String originalFileName, String filePath) {
        return new Paper(originalFileName, filePath);
    }

    /**
     * 标记为待解析状态。
     */
    public void markQueued() {
        this.parseStatus = ParseStatus.PENDING;
        touch();
    }

    /**
     * 标记为解析中。
     */
    public void markProcessing() {
        this.parseStatus = ParseStatus.PROCESSING;
        touch();
    }

    /**
     * 标记为解析完成。
     */
    public void markReady() {
        this.parseStatus = ParseStatus.READY;
        touch();
    }

    /**
     * 标记为解析失败。
     */
    public void markFailed() {
        this.parseStatus = ParseStatus.FAILED;
        touch();
    }

    /**
     * 将 AI 解析结果回写到论文主表。
     *
     * @param parseResult AI 解析结果
     */
    public void applyParseResult(AiPaperClient.ParsePdfResponse parseResult) {
        if (StringUtils.hasText(parseResult.title())) {
            this.title = trimToLength(parseResult.title(), TITLE_MAX_LENGTH);
        }
        this.authors = defaultIfNull(trimToLength(String.join(", ", parseResult.authors()), AUTHORS_MAX_LENGTH), "");
        this.publicationYear = parseResult.publicationYear();
        this.venue = blankToNull(parseResult.venue(), VENUE_MAX_LENGTH);
        this.abstractText = blankToNull(parseResult.abstractText());
        this.aiSummary = blankToNull(parseResult.aiSummary());
        this.summaryProblem = blankToNull(parseResult.summaryProblem());
        this.summaryMethod = blankToNull(parseResult.summaryMethod());
        this.summaryConclusion = blankToNull(parseResult.summaryConclusion());
        this.summaryValue = blankToNull(parseResult.summaryValue());
        this.keywords = trimToLength(TextNormalizer.joinKeywords(parseResult.keywords()), KEYWORDS_MAX_LENGTH);
        markReady();
    }

    /**
     * 用人工修正结果更新论文主信息。
     *
     * @param request 管理端修改请求
     */
    public void updateMetadata(UpdatePaperRequest request) {
        if (StringUtils.hasText(request.title())) {
            this.title = trimToLength(request.title(), TITLE_MAX_LENGTH);
        }
        if (request.authors() != null) {
            this.authors = defaultIfNull(trimToLength(request.authors(), AUTHORS_MAX_LENGTH), "");
        }
        if (request.publicationYear() != null) {
            this.publicationYear = request.publicationYear();
        }
        if (request.venue() != null) {
            this.venue = blankToNull(request.venue(), VENUE_MAX_LENGTH);
        }
        if (request.abstractText() != null) {
            this.abstractText = blankToNull(request.abstractText());
        }
        if (request.aiSummary() != null) {
            this.aiSummary = blankToNull(request.aiSummary());
        }
        if (request.summaryProblem() != null) {
            this.summaryProblem = blankToNull(request.summaryProblem());
        }
        if (request.summaryMethod() != null) {
            this.summaryMethod = blankToNull(request.summaryMethod());
        }
        if (request.summaryConclusion() != null) {
            this.summaryConclusion = blankToNull(request.summaryConclusion());
        }
        if (request.summaryValue() != null) {
            this.summaryValue = blankToNull(request.summaryValue());
        }
        if (request.keywords() != null) {
            this.keywords = trimToLength(TextNormalizer.joinKeywords(request.keywords()), KEYWORDS_MAX_LENGTH);
        }
        touch();
    }

    /**
     * 替换论文切片集合。
     *
     * @param newChunks 新切片列表
     */
    public void replaceChunks(List<PaperChunk> newChunks) {
        this.chunks.clear();
        newChunks.forEach(this::addChunk);
        touch();
    }

    /**
     * 替换参考文献集合。
     *
     * @param newReferences 新参考文献列表
     */
    public void replaceReferences(List<PaperReference> newReferences) {
        this.references.clear();
        newReferences.forEach(this::addReference);
        touch();
    }

    /**
     * 添加切片并维护双向关联。
     *
     * @param chunk 新切片
     */
    public void addChunk(PaperChunk chunk) {
        chunk.attachTo(this);
        this.chunks.add(chunk);
    }

    /**
     * 添加参考文献并维护双向关联。
     *
     * @param reference 参考文献
     */
    public void addReference(PaperReference reference) {
        reference.attachTo(this);
        this.references.add(reference);
    }

    /**
     * 返回关键字列表。
     *
     * @return 关键字列表
     */
    public List<String> keywordList() {
        return TextNormalizer.splitKeywords(this.keywords);
    }

    /**
     * 获取主键。
     *
     * @return 论文主键
     */
    public Long getId() {
        return id;
    }

    /**
     * 获取标题。
     *
     * @return 论文标题
     */
    public String getTitle() {
        return title;
    }

    /**
     * 获取作者字段。
     *
     * @return 作者文本
     */
    public String getAuthors() {
        return authors;
    }

    /**
     * 获取年份。
     *
     * @return 发表年份
     */
    public Integer getPublicationYear() {
        return publicationYear;
    }

    /**
     * 获取期刊或会议信息。
     *
     * @return 载体信息
     */
    public String getVenue() {
        return venue;
    }

    /**
     * 获取原始摘要。
     *
     * @return 原始摘要
     */
    public String getAbstractText() {
        return abstractText;
    }

    /**
     * 获取 AI 阅读摘要。
     *
     * @return 阅读摘要
     */
    public String getAiSummary() {
        return aiSummary;
    }

    /**
     * 获取研究问题摘要。
     *
     * @return 研究问题
     */
    public String getSummaryProblem() {
        return summaryProblem;
    }

    /**
     * 获取核心方法摘要。
     *
     * @return 核心方法
     */
    public String getSummaryMethod() {
        return summaryMethod;
    }

    /**
     * 获取主要结论摘要。
     *
     * @return 主要结论
     */
    public String getSummaryConclusion() {
        return summaryConclusion;
    }

    /**
     * 获取阅读价值摘要。
     *
     * @return 阅读价值
     */
    public String getSummaryValue() {
        return summaryValue;
    }

    /**
     * 获取关键字原始文本。
     *
     * @return 关键字文本
     */
    public String getKeywords() {
        return keywords;
    }

    /**
     * 获取原始文件名。
     *
     * @return 原始文件名
     */
    public String getOriginalFileName() {
        return originalFileName;
    }

    /**
     * 获取文件路径。
     *
     * @return 文件路径
     */
    public String getFilePath() {
        return filePath;
    }

    /**
     * 获取解析状态。
     *
     * @return 解析状态
     */
    public ParseStatus getParseStatus() {
        return parseStatus;
    }

    /**
     * 获取创建时间。
     *
     * @return 创建时间
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 获取更新时间。
     *
     * @return 更新时间
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 获取切片列表。
     *
     * @return 切片集合
     */
    public List<PaperChunk> getChunks() {
        return chunks;
    }

    /**
     * 获取参考文献列表。
     *
     * @return 参考文献集合
     */
    public List<PaperReference> getReferences() {
        return references;
    }

    /**
     * 获取文件名推导出的初始标题。
     *
     * @param originalFileName 原始文件名
     * @return 初始标题
     */
    private static String deriveTitleFromFileName(String originalFileName) {
        Path file_name = Path.of(originalFileName);
        String source = file_name.getFileName().toString();
        int dot_index = source.lastIndexOf('.');
        String title = dot_index > 0 ? source.substring(0, dot_index) : source;
        return title.replace('_', ' ').trim();
    }

    /**
     * 将空白字符串转换为 null。
     *
     * @param source 原始文本
     * @return 处理结果
     */
    private String blankToNull(String source) {
        return StringUtils.hasText(source) ? source.trim() : null;
    }

    private String blankToNull(String source, int maxLength) {
        return StringUtils.hasText(source) ? trimToLength(source, maxLength) : null;
    }

    private static String trimToLength(String source, int maxLength) {
        if (source == null) {
            return null;
        }
        String trimmed = source.trim();
        if (trimmed.length() <= maxLength) {
            return trimmed;
        }
        return trimmed.substring(0, maxLength).trim();
    }

    private static String defaultIfNull(String source, String fallback) {
        return source == null ? fallback : source;
    }

    /**
     * 刷新更新时间。
     */
    private void touch() {
        this.updatedAt = LocalDateTime.now();
    }
}
