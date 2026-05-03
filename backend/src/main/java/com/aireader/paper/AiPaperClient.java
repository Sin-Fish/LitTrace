package com.aireader.paper;

import com.aireader.core.exception.BusinessException;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Objects;

/**
 * 访问 FastAPI AI 服务的客户端。
 */
@Component
public class AiPaperClient {

    private final RestClient restClient;

    public AiPaperClient(RestClient aiServiceRestClient) {
        this.restClient = aiServiceRestClient;
    }

    /**
     * 调用 AI 服务解析 PDF。
     *
     * @param filePath 本地 PDF 路径
     * @return 解析结果
     */
    public ParsePdfResponse parsePaper(String filePath) {
        try {
            ParsePdfResponse response = restClient.post()
                    .uri("/ai/parse-pdf")
                    .body(new ParsePdfRequest(filePath))
                    .retrieve()
                    .body(ParsePdfResponse.class);
            return Objects.requireNonNull(response, "AI 服务未返回解析结果");
        } catch (RestClientException exception) {
            throw new BusinessException("调用 AI 解析服务失败：" + exception.getMessage());
        }
    }

    /**
     * 调用 AI 服务执行问答。
     *
     * @param question 用户问题
     * @param scope 检索范围
     * @param chunks 候选切片
     * @return 问答结果
     */
    public RagQueryResponse askQuestion(String question, QaScope scope, List<RagChunk> chunks) {
        try {
            RagQueryResponse response = restClient.post()
                    .uri("/ai/rag-query")
                    .body(new RagQueryRequest(question, scope.name(), chunks))
                    .retrieve()
                    .body(RagQueryResponse.class);
            return Objects.requireNonNull(response, "AI 服务未返回问答结果");
        } catch (RestClientException exception) {
            throw new BusinessException("调用 AI 问答服务失败：" + exception.getMessage());
        }
    }

    /**
     * PDF 解析请求。
     *
     * @param filePath 文件路径
     */
    private record ParsePdfRequest(@JsonProperty("file_path") String filePath) {
    }

    /**
     * PDF 解析响应。
     *
     * @param title 论文标题
     * @param authors 作者列表
     * @param publicationYear 年份
     * @param venue 载体
     * @param abstractText 原始摘要
     * @param aiSummary AI 阅读摘要
     * @param summaryProblem 研究问题
     * @param summaryMethod 核心方法
     * @param summaryConclusion 主要结论
     * @param summaryValue 阅读价值
     * @param keywords 关键字
     * @param references 参考文献
     * @param chunks 切片
     */
    public record ParsePdfResponse(
            String title,
            List<String> authors,
            @JsonProperty("publication_year") Integer publicationYear,
            String venue,
            @JsonProperty("abstract_text") String abstractText,
            @JsonProperty("ai_summary") String aiSummary,
            @JsonProperty("summary_problem") String summaryProblem,
            @JsonProperty("summary_method") String summaryMethod,
            @JsonProperty("summary_conclusion") String summaryConclusion,
            @JsonProperty("summary_value") String summaryValue,
            List<String> keywords,
            List<ReferenceItem> references,
            List<ChunkItem> chunks
    ) {
        public ParsePdfResponse {
            authors = authors == null ? List.of() : authors;
            keywords = keywords == null ? List.of() : keywords;
            references = references == null ? List.of() : references;
            chunks = chunks == null ? List.of() : chunks;
        }
    }

    /**
     * 参考文献条目。
     *
     * @param rawReference 原始参考文献
     * @param refTitle 提取标题
     * @param refAuthors 提取作者
     * @param refYear 提取年份
     */
    public record ReferenceItem(
            @JsonProperty("raw_reference") String rawReference,
            @JsonProperty("ref_title") String refTitle,
            @JsonProperty("ref_authors") String refAuthors,
            @JsonProperty("ref_year") Integer refYear
    ) {
    }

    /**
     * 切片条目。
     *
     * @param sectionTitle 章节标题
     * @param pageNo 页码
     * @param chunkText 切片文本
     * @param embeddingId 向量键
     */
    public record ChunkItem(
            @JsonProperty("section_title") String sectionTitle,
            @JsonProperty("page_no") Integer pageNo,
            @JsonProperty("chunk_text") String chunkText,
            @JsonProperty("embedding_id") String embeddingId
    ) {
    }

    /**
     * 问答请求。
     *
     * @param question 用户问题
     * @param scope 检索范围
     * @param chunks 候选切片
     */
    private record RagQueryRequest(String question, String scope, List<RagChunk> chunks) {
    }

    /**
     * 问答候选切片。
     *
     * @param paperId 论文主键
     * @param paperTitle 论文标题
     * @param sectionTitle 章节标题
     * @param pageNo 页码
     * @param chunkText 切片文本
     */
    public record RagChunk(
            @JsonProperty("paper_id") Long paperId,
            @JsonProperty("paper_title") String paperTitle,
            @JsonProperty("section_title") String sectionTitle,
            @JsonProperty("page_no") Integer pageNo,
            @JsonProperty("chunk_text") String chunkText
    ) {
    }

    /**
     * 问答响应。
     *
     * @param answer 回答内容
     * @param evidences 证据列表
     */
    public record RagQueryResponse(String answer, List<RagEvidence> evidences) {
        public RagQueryResponse {
            evidences = evidences == null ? List.of() : evidences;
        }
    }

    /**
     * 问答证据。
     *
     * @param paperId 论文主键
     * @param paperTitle 论文标题
     * @param sectionTitle 章节标题
     * @param pageNo 页码
     * @param excerpt 证据文本
     * @param score 相关度分值
     */
    public record RagEvidence(
            @JsonProperty("paper_id") Long paperId,
            @JsonProperty("paper_title") String paperTitle,
            @JsonProperty("section_title") String sectionTitle,
            @JsonProperty("page_no") Integer pageNo,
            String excerpt,
            double score
    ) {
    }
}
