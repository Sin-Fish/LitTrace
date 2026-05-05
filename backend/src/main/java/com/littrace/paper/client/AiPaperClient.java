package com.littrace.paper.client;

import com.littrace.core.config.AiServiceProperties;
import com.littrace.core.exception.BusinessException;
import com.littrace.paper.domain.*;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Objects;

/**
 * 璁块棶 FastAPI AI 鏈嶅姟鐨勫鎴风銆? */
@Component
public class AiPaperClient {

    private final RestClient restClient;

    public AiPaperClient(RestClient aiServiceRestClient) {
        this.restClient = aiServiceRestClient;
    }

    /**
     * 璋冪敤 AI 鏈嶅姟瑙ｆ瀽 PDF銆?     *
     * @param filePath 鏈湴 PDF 璺緞
     * @return 瑙ｆ瀽缁撴灉
     */
    public ParsePdfResponse parsePaper(String filePath) {
        try {
            ParsePdfResponse response = restClient.post()
                    .uri("/ai/parse-pdf")
                    .body(new ParsePdfRequest(filePath))
                    .retrieve()
                    .body(ParsePdfResponse.class);
            return Objects.requireNonNull(response, "AI 解析服务未返回有效结果");
        } catch (RestClientException exception) {
            throw new BusinessException("调用 AI 解析服务失败: " + exception.getMessage());
        }
    }

    /**
     * 璋冪敤 AI 鏈嶅姟鎵ц闂瓟銆?     *
     * @param question 鐢ㄦ埛闂
     * @param scope 妫€绱㈣寖鍥?     * @param chunks 鍊欓€夊垏鐗?     * @return 闂瓟缁撴灉
     */
    public RagQueryResponse askQuestion(String question, QaScope scope, List<RagChunk> chunks) {
        try {
            RagQueryResponse response = restClient.post()
                    .uri("/ai/rag-query")
                    .body(new RagQueryRequest(question, scope.name(), chunks))
                    .retrieve()
                    .body(RagQueryResponse.class);
            return Objects.requireNonNull(response, "AI 问答服务未返回有效结果");
        } catch (RestClientException exception) {
            throw new BusinessException("调用 AI 问答服务失败: " + exception.getMessage());
        }
    }

    /**
     * PDF 瑙ｆ瀽璇锋眰銆?     *
     * @param filePath 鏂囦欢璺緞
     */
    private record ParsePdfRequest(@JsonProperty("file_path") String filePath) {
    }

    /**
     * PDF 瑙ｆ瀽鍝嶅簲銆?     *
     * @param title 璁烘枃鏍囬
     * @param authors 浣滆€呭垪琛?     * @param publicationYear 骞翠唤
     * @param venue 杞戒綋
     * @param abstractText 鍘熷鎽樿
     * @param aiSummary AI 闃呰鎽樿
     * @param summaryProblem 鐮旂┒闂
     * @param summaryMethod 鏍稿績鏂规硶
     * @param summaryConclusion 涓昏缁撹
     * @param summaryValue 闃呰浠峰€?     * @param keywords 鍏抽敭瀛?     * @param references 鍙傝€冩枃鐚?     * @param chunks 鍒囩墖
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
     * 鍙傝€冩枃鐚潯鐩€?     *
     * @param rawReference 鍘熷鍙傝€冩枃鐚?     * @param refTitle 鎻愬彇鏍囬
     * @param refAuthors 鎻愬彇浣滆€?     * @param refYear 鎻愬彇骞翠唤
     */
    public record ReferenceItem(
            @JsonProperty("raw_reference") String rawReference,
            @JsonProperty("ref_title") String refTitle,
            @JsonProperty("ref_authors") String refAuthors,
            @JsonProperty("ref_year") Integer refYear
    ) {
    }

    /**
     * 鍒囩墖鏉＄洰銆?     *
     * @param sectionTitle 绔犺妭鏍囬
     * @param pageNo 椤电爜
     * @param chunkText 鍒囩墖鏂囨湰
     * @param embeddingId 鍚戦噺閿?     */
    public record ChunkItem(
            @JsonProperty("section_title") String sectionTitle,
            @JsonProperty("page_no") Integer pageNo,
            @JsonProperty("chunk_text") String chunkText,
            @JsonProperty("embedding_id") String embeddingId
    ) {
    }

    /**
     * 闂瓟璇锋眰銆?     *
     * @param question 鐢ㄦ埛闂
     * @param scope 妫€绱㈣寖鍥?     * @param chunks 鍊欓€夊垏鐗?     */
    private record RagQueryRequest(String question, String scope, List<RagChunk> chunks) {
    }

    /**
     * 闂瓟鍊欓€夊垏鐗囥€?     *
     * @param paperId 璁烘枃涓婚敭
     * @param paperTitle 璁烘枃鏍囬
     * @param sectionTitle 绔犺妭鏍囬
     * @param pageNo 椤电爜
     * @param chunkText 鍒囩墖鏂囨湰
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
     * 闂瓟鍝嶅簲銆?     *
     * @param answer 鍥炵瓟鍐呭
     * @param evidences 璇佹嵁鍒楄〃
     */
    public record RagQueryResponse(String answer, List<RagEvidence> evidences) {
        public RagQueryResponse {
            evidences = evidences == null ? List.of() : evidences;
        }
    }

    /**
     * 闂瓟璇佹嵁銆?     *
     * @param paperId 璁烘枃涓婚敭
     * @param paperTitle 璁烘枃鏍囬
     * @param sectionTitle 绔犺妭鏍囬
     * @param pageNo 椤电爜
     * @param excerpt 璇佹嵁鏂囨湰
     * @param score 鐩稿叧搴﹀垎鍊?     */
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

