package com.emm.mygame.backend.learning.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ReviewFormatTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-12-01T09:00:00Z");
  private static final Instant LAST_REVIEW_AT = Instant.parse("2026-12-21T09:00:00Z");

  @Test
  void a_card_never_reviewed_asks_for_recognition() {
    assertThat(ReviewFormat.of(new EnteredCard(ENTERED_AT))).isEqualTo(ReviewFormat.RECOGNITION);
  }

  @ParameterizedTest
  @ValueSource(doubles = {0.4, 7, 30})
  void a_card_in_learning_asks_for_recognition_at_any_stability(double stabilityDays) {
    assertThat(ReviewFormat.of(onStep(StepPhase.LEARNING, stabilityDays)))
        .isEqualTo(ReviewFormat.RECOGNITION);
  }

  @ParameterizedTest
  @ValueSource(doubles = {0.4, 7, 30})
  void a_card_in_relearning_asks_for_recall_at_any_stability(double stabilityDays) {
    assertThat(ReviewFormat.of(onStep(StepPhase.RELEARNING, stabilityDays)))
        .isEqualTo(ReviewFormat.RECALL);
  }

  @Test
  void a_card_in_review_under_7_days_asks_for_recall() {
    assertThat(ReviewFormat.of(inReview(6.99))).isEqualTo(ReviewFormat.RECALL);
  }

  @Test
  void a_card_in_review_from_7_days_asks_for_a_sentence() {
    assertThat(ReviewFormat.of(inReview(7))).isEqualTo(ReviewFormat.SENTENCE);
  }

  private static CardOnStep onStep(StepPhase phase, double stabilityDays) {
    return new CardOnStep(ENTERED_AT, phase, 0, memoryOf(stabilityDays), false);
  }

  private static CardInReview inReview(double stabilityDays) {
    return new CardInReview(ENTERED_AT, memoryOf(stabilityDays), false);
  }

  private static RecalledMemory memoryOf(double stabilityDays) {
    return new RecalledMemory(stabilityDays, 5, LAST_REVIEW_AT, MemoryRating.GOOD);
  }
}
