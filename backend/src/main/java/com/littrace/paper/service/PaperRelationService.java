package com.littrace.paper.service;

import com.littrace.core.api.PageResponse;
import com.littrace.core.config.StorageProperties;
import com.littrace.core.exception.BusinessException;
import com.littrace.core.util.BigramSimilarityCalculator;
import com.littrace.core.util.TextNormalizer;
import com.littrace.paper.client.AiPaperClient;
import com.littrace.paper.domain.*;
import com.littrace.paper.dto.*;
import com.littrace.paper.mapper.PaperMapper;
import com.littrace.paper.repository.*;
import com.littrace.paper.worker.PaperParsingWorker;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 寮曠敤鍏崇郴閲嶅缓鏈嶅姟銆? */
@Service
public class PaperRelationService {

    private final PaperRepository paperRepository;
    private final PaperRelationRepository paperRelationRepository;
    private final BigramSimilarityCalculator similarityCalculator;

    public PaperRelationService(
            PaperRepository paperRepository,
            PaperRelationRepository paperRelationRepository,
            BigramSimilarityCalculator similarityCalculator
    ) {
        this.paperRepository = paperRepository;
        this.paperRelationRepository = paperRelationRepository;
        this.similarityCalculator = similarityCalculator;
    }

    /**
     * 閲嶅缓鍏ㄥ簱鏄惧紡寮曠敤鍏崇郴銆?     */
    @Transactional
    public void rebuildAllRelations() {
        List<Paper> papers = paperRepository.findAll();
        paperRelationRepository.deleteAllInBatch();

        List<PaperRelation> relations = new ArrayList<>();
        Set<String> relation_keys = new HashSet<>();

        for (Paper paper : papers) {
            for (PaperReference reference : paper.getReferences()) {
                ReferenceMatch match = findBestMatch(reference, paper, papers);
                reference.updateMatch(match.matchedPaperId(), match.matchScore());
                if (match.matchedPaper() != null) {
                    String relation_key = paper.getId() + "->" + match.matchedPaper().getId();
                    if (relation_keys.add(relation_key)) {
                        relations.add(PaperRelation.create(
                                paper,
                                match.matchedPaper(),
                                RelationType.CITES,
                                match.matchScore(),
                                reference.getRawReference()
                        ));
                    }
                }
            }
        }

        paperRelationRepository.saveAll(relations);
    }

    /**
     * 涓哄崟鏉″弬鑰冩枃鐚鎵炬渶浣冲尮閰嶃€?     *
     * @param reference 鍙傝€冩枃鐚?     * @param owner 鎵€灞炶鏂?     * @param candidatePapers 鍊欓€夎鏂?     * @return 鍖归厤缁撴灉
     */
    private ReferenceMatch findBestMatch(PaperReference reference, Paper owner, List<Paper> candidatePapers) {
        if (!StringUtils.hasText(reference.getRefTitle())) {
            return ReferenceMatch.unmatched(0.0);
        }

        String normalized_reference_title = TextNormalizer.normalizeTitle(reference.getRefTitle());
        Paper best_paper = null;
        double best_score = 0.0;
        double second_score = 0.0;

        for (Paper candidate : candidatePapers) {
            if (candidate.getId().equals(owner.getId())) {
                continue;
            }
            String normalized_candidate_title = TextNormalizer.normalizeTitle(candidate.getTitle());
            if (normalized_candidate_title.isEmpty()) {
                continue;
            }

            double score = similarityCalculator.calculate(normalized_reference_title, normalized_candidate_title);
            if (reference.getRefYear() != null && reference.getRefYear().equals(candidate.getPublicationYear())) {
                score = Math.min(1.0, score + 0.04);
            }
            if (score > best_score) {
                second_score = best_score;
                best_score = score;
                best_paper = candidate;
            } else if (score > second_score) {
                second_score = score;
            }
        }

        boolean year_matched = best_paper != null
                && reference.getRefYear() != null
                && reference.getRefYear().equals(best_paper.getPublicationYear());
        boolean score_enough = best_score >= 0.92 || (year_matched && best_score >= 0.80);
        boolean unambiguous = best_score - second_score >= 0.03 || best_score >= 0.97;

        if (best_paper != null && score_enough && unambiguous) {
            return ReferenceMatch.matched(best_paper, best_score);
        }
        return ReferenceMatch.unmatched(best_score);
    }

    /**
     * 寮曠敤鍖归厤缁撴灉銆?     *
     * @param matchedPaper 鍖归厤鍒扮殑璁烘枃
     * @param matchScore 鍖归厤鍒嗗€?     */
    private record ReferenceMatch(Paper matchedPaper, Double matchScore) {

        private static ReferenceMatch matched(Paper matchedPaper, Double matchScore) {
            return new ReferenceMatch(matchedPaper, matchScore);
        }

        private static ReferenceMatch unmatched(Double matchScore) {
            return new ReferenceMatch(null, matchScore);
        }

        private Long matchedPaperId() {
            return matchedPaper == null ? null : matchedPaper.getId();
        }
    }
}

