package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CardScheduleTest {

  private static final Instant REVIEWED_AT = Instant.parse("2022-11-29T12:30:00Z");
  private static final CardSchedule SCHEDULE = new CardSchedule(MemoryTerms.DEFAULT);

  @Test
  void a_card_never_reviewed_is_due_at_its_entry() {
    assertThat(SCHEDULE.computeDueInstant(new EnteredCard(REVIEWED_AT))).isEqualTo(REVIEWED_AT);
  }

  @Test
  void again_at_the_first_learning_step_waits_that_step() {
    assertThat(waitOf(cardOnStep(StepPhase.LEARNING, 0, MemoryRating.AGAIN)))
        .isEqualTo(Duration.ofSeconds(60));
  }

  @Test
  void hard_at_the_first_learning_step_waits_the_mean_of_the_first_two() {
    assertThat(waitOf(cardOnStep(StepPhase.LEARNING, 0, MemoryRating.HARD)))
        .isEqualTo(Duration.ofSeconds(330));
  }

  @Test
  void hard_at_the_only_relearning_step_waits_one_and_a_half_times_that_step() {
    assertThat(waitOf(cardOnStep(StepPhase.RELEARNING, 0, MemoryRating.HARD)))
        .isEqualTo(Duration.ofSeconds(900));
  }

  @Test
  void an_interval_of_two_and_a_half_days_rounds_to_the_even_day() {
    assertThat(waitOf(cardInReviewWithStability(2.5))).isEqualTo(Duration.ofDays(2));
  }

  @Test
  void an_interval_of_three_and_a_half_days_rounds_to_the_even_day() {
    assertThat(waitOf(cardInReviewWithStability(3.5))).isEqualTo(Duration.ofDays(4));
  }

  @Test
  void an_interval_that_rounds_to_no_day_waits_one() {
    assertThat(waitOf(cardInReviewWithStability(0.01))).isEqualTo(Duration.ofDays(1));
  }

  @Test
  void an_interval_over_the_maximum_waits_the_maximum() {
    assertThat(waitOf(cardInReviewWithStability(50_000))).isEqualTo(Duration.ofDays(36_500));
  }

  @Test
  void refuses_a_step_the_terms_do_not_hold() {
    CardOnStep onAnUnknownStep = cardOnStep(StepPhase.LEARNING, 2, MemoryRating.GOOD);

    assertThatThrownBy(() -> SCHEDULE.computeDueInstant(onAnUnknownStep))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static Duration waitOf(MemoryCard card) {
    return Duration.between(REVIEWED_AT, SCHEDULE.computeDueInstant(card));
  }

  private static CardOnStep cardOnStep(StepPhase phase, int step, MemoryRating lastRating) {
    var memory = new RecalledMemory(1, 5, REVIEWED_AT, lastRating);
    return new CardOnStep(REVIEWED_AT, phase, step, memory, false);
  }

  private static CardInReview cardInReviewWithStability(double stability) {
    var memory = new RecalledMemory(stability, 5, REVIEWED_AT, MemoryRating.GOOD);
    return new CardInReview(REVIEWED_AT, memory, false);
  }
}
