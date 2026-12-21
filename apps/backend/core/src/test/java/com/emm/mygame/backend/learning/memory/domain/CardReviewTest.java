package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class CardReviewTest {

  private static final Instant ENTERED_AT = Instant.parse("2022-11-22T12:30:00Z");
  private static final Instant LAST_REVIEW_AT = Instant.parse("2022-11-29T12:30:00Z");
  private static final Instant A_WEEK_LATER = LAST_REVIEW_AT.plus(Duration.ofDays(7));
  private static final RecalledMemory MEMORY =
      new RecalledMemory(8, 5, LAST_REVIEW_AT, MemoryRating.GOOD);
  private static final CardInReview IN_REVIEW = new CardInReview(ENTERED_AT, MEMORY, false);
  private static final CardReview REVIEW = new CardReview(MemoryTerms.DEFAULT);

  @Test
  void good_a_week_after_the_last_review_retains_a_card_in_review() {
    assertThat(REVIEW.reviewed(IN_REVIEW, MemoryRating.GOOD, A_WEEK_LATER).retainedAt())
        .contains(A_WEEK_LATER);
  }

  @Test
  void good_a_week_after_the_last_review_retains_a_card_in_relearning() {
    var inRelearning = new CardOnStep(ENTERED_AT, StepPhase.RELEARNING, 0, MEMORY, false);

    assertThat(REVIEW.reviewed(inRelearning, MemoryRating.GOOD, A_WEEK_LATER).retainedAt())
        .contains(A_WEEK_LATER);
  }

  @Test
  void good_a_week_after_the_last_review_never_retains_a_card_in_learning() {
    var inLearning = new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 1, MEMORY, false);

    assertThat(REVIEW.reviewed(inLearning, MemoryRating.GOOD, A_WEEK_LATER).retainedAt()).isEmpty();
  }

  @Test
  void good_a_millisecond_short_of_a_week_retains_nothing() {
    Instant justShort = A_WEEK_LATER.minusMillis(1);

    assertThat(REVIEW.reviewed(IN_REVIEW, MemoryRating.GOOD, justShort).retainedAt()).isEmpty();
  }

  @Test
  void any_rating_but_good_clears_a_retained_card() {
    var retained = new CardInReview(ENTERED_AT, MEMORY, true);

    assertThat(List.of(MemoryRating.AGAIN, MemoryRating.HARD, MemoryRating.EASY))
        .allSatisfy(rating ->
            assertThat(REVIEW.reviewed(retained, rating, A_WEEK_LATER).retainedAt())
                .as("%s", rating)
                .isEmpty());
  }

  @Test
  void a_review_keeps_the_instant_the_card_entered() {
    assertThat(REVIEW.reviewed(IN_REVIEW, MemoryRating.AGAIN, A_WEEK_LATER).enteredAt())
        .isEqualTo(ENTERED_AT);
  }

  @Test
  void again_in_review_stays_in_review_when_the_terms_hold_no_relearning_step() {
    var withoutRelearning =
        new MemoryTerms(MemoryTerms.DEFAULT.parameters(), 0.9, List.of(60, 600), List.of(), 36_500);

    assertThat(
            new CardReview(withoutRelearning).reviewed(IN_REVIEW, MemoryRating.AGAIN, A_WEEK_LATER))
        .isInstanceOf(CardInReview.class);
  }

  @Test
  void a_step_the_terms_no_longer_hold_leads_to_review() {
    var pastItsSteps = new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 2, MEMORY, false);

    assertThat(REVIEW.reviewed(pastItsSteps, MemoryRating.HARD, A_WEEK_LATER))
        .isInstanceOf(CardInReview.class);
  }

  @Test
  void refuses_a_review_before_the_last_one() {
    Instant tooEarly = LAST_REVIEW_AT.minusMillis(1);

    assertThatThrownBy(() -> REVIEW.reviewed(IN_REVIEW, MemoryRating.GOOD, tooEarly))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
