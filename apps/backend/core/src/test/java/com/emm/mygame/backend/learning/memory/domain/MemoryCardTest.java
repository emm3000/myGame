package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class MemoryCardTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final Instant LAST_REVIEW_AT = Instant.parse("2026-11-12T09:00:00Z");
  private static final RecalledMemory MEMORY =
      new RecalledMemory(8, 5, LAST_REVIEW_AT, MemoryRating.GOOD);

  @Test
  void a_card_never_reviewed_is_keyed_by_the_instant_it_entered() {
    assertThat(new EnteredCard(ENTERED_AT).keyInstant()).isEqualTo(ENTERED_AT);
  }

  @Test
  void a_card_on_a_step_is_keyed_by_its_last_review() {
    var onStep = new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 0, MEMORY, false);

    assertThat(onStep.keyInstant()).isEqualTo(LAST_REVIEW_AT);
  }

  @Test
  void a_card_in_review_is_keyed_by_its_last_review() {
    assertThat(new CardInReview(ENTERED_AT, MEMORY, false).keyInstant()).isEqualTo(LAST_REVIEW_AT);
  }
}
