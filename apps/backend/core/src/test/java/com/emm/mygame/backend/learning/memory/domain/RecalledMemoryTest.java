package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RecalledMemoryTest {

  private static final Instant REVIEWED_AT = Instant.parse("2022-11-29T12:30:00Z");

  @ParameterizedTest
  @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY})
  void refuses_a_stability_that_is_not_a_positive_number(double stability) {
    assertThatThrownBy(() -> memoryOf(stability, 5)).isInstanceOf(IllegalArgumentException.class);
  }

  @ParameterizedTest
  @ValueSource(doubles = {0.99, 10.01, Double.NaN})
  void refuses_a_difficulty_outside_1_to_10(double difficulty) {
    assertThatThrownBy(() -> memoryOf(1, difficulty)).isInstanceOf(IllegalArgumentException.class);
  }

  @ParameterizedTest
  @ValueSource(doubles = {1, 10})
  void takes_a_difficulty_at_either_bound(double difficulty) {
    assertThatCode(() -> memoryOf(1, difficulty)).doesNotThrowAnyException();
  }

  private static RecalledMemory memoryOf(double stability, double difficulty) {
    return new RecalledMemory(stability, difficulty, REVIEWED_AT, MemoryRating.GOOD);
  }
}
