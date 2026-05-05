package com.littrace.paper;

import com.littrace.paper.client.*;
import com.littrace.paper.controller.*;
import com.littrace.paper.domain.*;
import com.littrace.paper.dto.*;
import com.littrace.paper.mapper.*;
import com.littrace.paper.repository.*;
import com.littrace.paper.service.*;
import com.littrace.paper.worker.*;


import com.littrace.core.util.BigramSimilarityCalculator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 鏍囬鐩镐技搴﹁绠楁祴璇曘€? */
class BigramSimilarityCalculatorTest {

    private final BigramSimilarityCalculator calculator = new BigramSimilarityCalculator();

    /**
     * 瀹屽叏鐩稿悓鏍囬搴斿緱鍒版渶楂樺垎銆?     */
    @Test
    void shouldReturnFullScoreForSameTitle() {
        assertThat(calculator.calculate("Attention Is All You Need", "Attention Is All You Need"))
                .isEqualTo(1.0);
    }

    /**
     * 鏄庢樉鐩稿叧鐨勬爣棰樺簲寰楀埌杈冮珮鍒嗗€笺€?     */
    @Test
    void shouldReturnHigherScoreForRelatedTitles() {
        double related_score = calculator.calculate(
                "Knowledge Tracing with Transformer Models",
                "A Transformer-Based Model for Knowledge Tracing"
        );
        double unrelated_score = calculator.calculate(
                "Knowledge Tracing with Transformer Models",
                "Image Segmentation on Medical Scans"
        );

        assertThat(related_score).isGreaterThan(unrelated_score);
        assertThat(related_score).isGreaterThan(0.45);
    }
}

