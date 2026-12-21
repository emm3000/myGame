package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class WholeDaysTest {

  private static final Instant REVIEWED_AT = Instant.parse("2022-11-29T12:30:00Z");

  @Test
  void a_day_counts_only_once_it_is_whole() {
    assertThat(WholeDays.between(REVIEWED_AT, REVIEWED_AT.plus(Duration.ofDays(2).minusMillis(1))))
        .isEqualTo(1);
  }

  @Test
  void a_millisecond_before_the_first_instant_is_a_day_before_it() {
    assertThat(WholeDays.between(REVIEWED_AT, REVIEWED_AT.minusMillis(1))).isEqualTo(-1);
  }
}
