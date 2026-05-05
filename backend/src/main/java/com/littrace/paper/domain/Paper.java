package com.littrace.paper.domain;

import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.dto.UpdatePaperRequest;

import com.littrace.core.util.TextNormalizer;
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
 * 璁烘枃涓昏〃瀹炰綋銆? */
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
     * 鍒涘缓鏂扮殑璁烘枃鍗犱綅璁板綍銆?     *
     * @param originalFileName 鍘熷鏂囦欢鍚?     * @param filePath 鐗╃悊鏂囦欢璺緞
     * @return 璁烘枃瀹炰綋
     */
    public static Paper create(String originalFileName, String filePath) {
        return new Paper(originalFileName, filePath);
    }

    /**
     * 鏍囪涓哄緟瑙ｆ瀽鐘舵€併€?     */
    public void markQueued() {
        this.parseStatus = ParseStatus.PENDING;
        touch();
    }

    /**
     * 鏍囪涓鸿В鏋愪腑銆?     */
    public void markProcessing() {
        this.parseStatus = ParseStatus.PROCESSING;
        touch();
    }

    /**
     * 鏍囪涓鸿В鏋愬畬鎴愩€?     */
    public void markReady() {
        this.parseStatus = ParseStatus.READY;
        touch();
    }

    /**
     * 鏍囪涓鸿В鏋愬け璐ャ€?     */
    public void markFailed() {
        this.parseStatus = ParseStatus.FAILED;
        touch();
    }

    /**
     * 灏?AI 瑙ｆ瀽缁撴灉鍥炲啓鍒拌鏂囦富琛ㄣ€?     *
     * @param parseResult AI 瑙ｆ瀽缁撴灉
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
     * 鐢ㄤ汉宸ヤ慨姝ｇ粨鏋滄洿鏂拌鏂囦富淇℃伅銆?     *
     * @param request 绠＄悊绔慨鏀硅姹?     */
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
     * 鏇挎崲璁烘枃鍒囩墖闆嗗悎銆?     *
     * @param newChunks 鏂板垏鐗囧垪琛?     */
    public void replaceChunks(List<PaperChunk> newChunks) {
        this.chunks.clear();
        newChunks.forEach(this::addChunk);
        touch();
    }

    /**
     * 鏇挎崲鍙傝€冩枃鐚泦鍚堛€?     *
     * @param newReferences 鏂板弬鑰冩枃鐚垪琛?     */
    public void replaceReferences(List<PaperReference> newReferences) {
        this.references.clear();
        newReferences.forEach(this::addReference);
        touch();
    }

    /**
     * 娣诲姞鍒囩墖骞剁淮鎶ゅ弻鍚戝叧鑱斻€?     *
     * @param chunk 鏂板垏鐗?     */
    public void addChunk(PaperChunk chunk) {
        chunk.attachTo(this);
        this.chunks.add(chunk);
    }

    /**
     * 娣诲姞鍙傝€冩枃鐚苟缁存姢鍙屽悜鍏宠仈銆?     *
     * @param reference 鍙傝€冩枃鐚?     */
    public void addReference(PaperReference reference) {
        reference.attachTo(this);
        this.references.add(reference);
    }

    /**
     * 杩斿洖鍏抽敭瀛楀垪琛ㄣ€?     *
     * @return 鍏抽敭瀛楀垪琛?     */
    public List<String> keywordList() {
        return TextNormalizer.splitKeywords(this.keywords);
    }

    /**
     * 鑾峰彇涓婚敭銆?     *
     * @return 璁烘枃涓婚敭
     */
    public Long getId() {
        return id;
    }

    /**
     * 鑾峰彇鏍囬銆?     *
     * @return 璁烘枃鏍囬
     */
    public String getTitle() {
        return title;
    }

    /**
     * 鑾峰彇浣滆€呭瓧娈点€?     *
     * @return 浣滆€呮枃鏈?     */
    public String getAuthors() {
        return authors;
    }

    /**
     * 鑾峰彇骞翠唤銆?     *
     * @return 鍙戣〃骞翠唤
     */
    public Integer getPublicationYear() {
        return publicationYear;
    }

    /**
     * 鑾峰彇鏈熷垔鎴栦細璁俊鎭€?     *
     * @return 杞戒綋淇℃伅
     */
    public String getVenue() {
        return venue;
    }

    /**
     * 鑾峰彇鍘熷鎽樿銆?     *
     * @return 鍘熷鎽樿
     */
    public String getAbstractText() {
        return abstractText;
    }

    /**
     * 鑾峰彇 AI 闃呰鎽樿銆?     *
     * @return 闃呰鎽樿
     */
    public String getAiSummary() {
        return aiSummary;
    }

    /**
     * 鑾峰彇鐮旂┒闂鎽樿銆?     *
     * @return 鐮旂┒闂
     */
    public String getSummaryProblem() {
        return summaryProblem;
    }

    /**
     * 鑾峰彇鏍稿績鏂规硶鎽樿銆?     *
     * @return 鏍稿績鏂规硶
     */
    public String getSummaryMethod() {
        return summaryMethod;
    }

    /**
     * 鑾峰彇涓昏缁撹鎽樿銆?     *
     * @return 涓昏缁撹
     */
    public String getSummaryConclusion() {
        return summaryConclusion;
    }

    /**
     * 鑾峰彇闃呰浠峰€兼憳瑕併€?     *
     * @return 闃呰浠峰€?     */
    public String getSummaryValue() {
        return summaryValue;
    }

    /**
     * 鑾峰彇鍏抽敭瀛楀師濮嬫枃鏈€?     *
     * @return 鍏抽敭瀛楁枃鏈?     */
    public String getKeywords() {
        return keywords;
    }

    /**
     * 鑾峰彇鍘熷鏂囦欢鍚嶃€?     *
     * @return 鍘熷鏂囦欢鍚?     */
    public String getOriginalFileName() {
        return originalFileName;
    }

    /**
     * 鑾峰彇鏂囦欢璺緞銆?     *
     * @return 鏂囦欢璺緞
     */
    public String getFilePath() {
        return filePath;
    }

    /**
     * 鑾峰彇瑙ｆ瀽鐘舵€併€?     *
     * @return 瑙ｆ瀽鐘舵€?     */
    public ParseStatus getParseStatus() {
        return parseStatus;
    }

    /**
     * 鑾峰彇鍒涘缓鏃堕棿銆?     *
     * @return 鍒涘缓鏃堕棿
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 鑾峰彇鏇存柊鏃堕棿銆?     *
     * @return 鏇存柊鏃堕棿
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 鑾峰彇鍒囩墖鍒楄〃銆?     *
     * @return 鍒囩墖闆嗗悎
     */
    public List<PaperChunk> getChunks() {
        return chunks;
    }

    /**
     * 鑾峰彇鍙傝€冩枃鐚垪琛ㄣ€?     *
     * @return 鍙傝€冩枃鐚泦鍚?     */
    public List<PaperReference> getReferences() {
        return references;
    }

    /**
     * 鑾峰彇鏂囦欢鍚嶆帹瀵煎嚭鐨勫垵濮嬫爣棰樸€?     *
     * @param originalFileName 鍘熷鏂囦欢鍚?     * @return 鍒濆鏍囬
     */
    private static String deriveTitleFromFileName(String originalFileName) {
        Path file_name = Path.of(originalFileName);
        String source = file_name.getFileName().toString();
        int dot_index = source.lastIndexOf('.');
        String title = dot_index > 0 ? source.substring(0, dot_index) : source;
        return title.replace('_', ' ').trim();
    }

    /**
     * 灏嗙┖鐧藉瓧绗︿覆杞崲涓?null銆?     *
     * @param source 鍘熷鏂囨湰
     * @return 澶勭悊缁撴灉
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
     * 鍒锋柊鏇存柊鏃堕棿銆?     */
    private void touch() {
        this.updatedAt = LocalDateTime.now();
    }
}

