package com.aireader.paper;

import com.aireader.core.util.BigramSimilarityCalculator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 标题相似度计算测试。
 */
class BigramSimilarityCalculatorTest {

    private final BigramSimilarityCalculator calculator = new BigramSimilarityCalculator();

    /**
     * 完全相同标题应得到最高分。
     */
    @Test
    void shouldReturnFullScoreForSameTitle() {
        assertThat(calculator.calculate("Attention Is All You Need", "Attention Is All You Need"))
                .isEqualTo(1.0);
    }

    /**
     * 明显相关的标题应得到较高分值。
     */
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
