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
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 閹恒劏宕橀崐娆撯偓澶庮啈閺傚洦婀囬崝掳鈧?
 */
@Service
public class RecommendationService {

    private static final int DEFAULT_SEED_LIMIT = 24;

    private final ExternalPaperRepository externalPaperRepository;
    private final PaperReferenceRepository paperReferenceRepository;

    public RecommendationService(
            ExternalPaperRepository externalPaperRepository,
            PaperReferenceRepository paperReferenceRepository
    ) {
        this.externalPaperRepository = externalPaperRepository;
        this.paperReferenceRepository = paperReferenceRepository;
    }

    /**
     * 闂呭繑婧€鐠囪褰囨稉鈧幍褰掆偓澶愵暯閸婃瑩鈧顔戦弬鍥モ偓?
     *
     * @param size 鏉╂柨娲栭弫浼村櫤
     * @return 闂呭繑婧€閸婃瑩鈧鍨悰?
     */
    @Transactional
    public List<ExternalPaperResponse> listRandomRecommendations(int size) {
        ensureSeedRecommendations();
        List<ExternalPaper> candidates = new ArrayList<>(externalPaperRepository.findAllByStatusOrderByCreatedAtDesc(ExternalPaperStatus.PENDING));
        Collections.shuffle(candidates);
        return candidates.stream()
                .limit(Math.max(size, 1))
                .map(PaperMapper::toExternalPaper)
                .toList();
    }

    /**
     * 鐏忓棗鈧瑩鈧顔戦弬鍥ㄧ垼鐠侀璐熷鎻掔穿閸忋儯鈧?
     *
     * @param recommendationId 閸婃瑩鈧顔戦弬鍥﹀瘜闁?
     * @return 閺囧瓨鏌婇崥搴ｆ畱閸婃瑩鈧顔戦弬?
     */
    @Transactional
    public ExternalPaperResponse importRecommendation(Long recommendationId) {
        ExternalPaper externalPaper = loadExternalPaper(recommendationId);
        externalPaper.markImported();
        return PaperMapper.toExternalPaper(externalPaper);
    }

    /**
     * 韫囩晫鏆愭稉鈧弶鈩冨腹閼芥劕鈧瑩鈧鈧?
     *
     * @param recommendationId 閸婃瑩鈧顔戦弬鍥﹀瘜闁?
     * @return 閺囧瓨鏌婇崥搴ｆ畱閸婃瑩鈧顔戦弬?
     */
    @Transactional
    public ExternalPaperResponse ignoreRecommendation(Long recommendationId) {
        ExternalPaper externalPaper = loadExternalPaper(recommendationId);
        externalPaper.markIgnored();
        return PaperMapper.toExternalPaper(externalPaper);
    }

    private void ensureSeedRecommendations() {
        if (!externalPaperRepository.findAllByStatusOrderByCreatedAtDesc(ExternalPaperStatus.PENDING).isEmpty()) {
            return;
        }

        Set<String> existingKeys = new LinkedHashSet<>();
        externalPaperRepository.findAll().forEach(paper -> existingKeys.add(candidateKey(paper.getTitle(), paper.getYear())));

        List<ExternalPaper> seeds = new ArrayList<>();
        for (PaperReference reference : paperReferenceRepository.findAll()) {
            if (reference.getMatchedPaperId() != null || !StringUtils.hasText(reference.getRefTitle())) {
                continue;
            }
            String key = candidateKey(reference.getRefTitle(), reference.getRefYear());
            if (!existingKeys.add(key)) {
                continue;
            }
            seeds.add(ExternalPaper.create(
                    reference.getRefTitle().trim(),
                    reference.getRefAuthors(),
                    reference.getRefYear(),
                    null,
                    null,
                    "reference_seed"
            ));
            if (seeds.size() >= DEFAULT_SEED_LIMIT) {
                break;
            }
        }

        if (!seeds.isEmpty()) {
            externalPaperRepository.saveAll(seeds);
        }
    }

    private ExternalPaper loadExternalPaper(Long recommendationId) {
        return externalPaperRepository.findById(recommendationId)
                .orElseThrow(() -> new BusinessException("未找到对应推荐记录: " + recommendationId));
    }

    private String candidateKey(String title, Integer year) {
        return TextNormalizer.normalizeTitle(title) + "#" + (year == null ? "" : year);
    }
}

