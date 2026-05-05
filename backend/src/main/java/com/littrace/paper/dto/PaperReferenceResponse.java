package com.littrace.paper.dto;

import com.littrace.paper.domain.*;

/**
 * 鍙傝€冩枃鐚搷搴旂粨鏋勩€? *
 * @param id 涓婚敭
 * @param rawReference 鍘熷鍙傝€冩枃鐚瓧绗︿覆
 * @param refTitle 鎻愬彇鏍囬
 * @param refAuthors 鎻愬彇浣滆€? * @param refYear 鎻愬彇骞翠唤
 * @param matchedPaperId 鍖归厤鍒扮殑璁烘枃涓婚敭
 * @param matchedPaperTitle 鍖归厤鍒扮殑璁烘枃鏍囬
 * @param matchScore 鍖归厤鍒嗗€? */
public record PaperReferenceResponse(
        Long id,
        String rawReference,
        String refTitle,
        String refAuthors,
        Integer refYear,
        Long matchedPaperId,
        String matchedPaperTitle,
        Double matchScore
) {
}

