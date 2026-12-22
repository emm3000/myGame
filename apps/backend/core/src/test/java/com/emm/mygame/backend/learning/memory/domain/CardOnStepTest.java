package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class CardOnStepTest {

  private static final Instant REVIEWED_AT = Instant.parse("2022-11-29T12:30:00Z");

  @Test
  void refuses_a_negative_step() {
    var memory = new RecalledMemory(1, 5, REVIEWED_AT, MemoryRating.GOOD);

    assertThatThrownBy(() -> new CardOnStep(REVIEWED_AT, StepPhase.LEARNING, -1, memory, false))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void refuses_a_retained_card_in_learning() {
    var memory = new RecalledMemory(1, 5, REVIEWED_AT, MemoryRating.GOOD);

    assertThatThrownBy(() -> new CardOnStep(REVIEWED_AT, StepPhase.LEARNING, 0, memory, true))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
