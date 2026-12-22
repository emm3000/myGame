package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class MemoryModelTest {

  private static final Instant REVIEWED_AT = Instant.parse("2022-11-29T12:30:00Z");
  private static final MemoryModel MODEL = new MemoryModel(MemoryTerms.DEFAULT);
  private static final RecalledMemory STABLE_FOR_TEN_DAYS =
      new RecalledMemory(10, 5, REVIEWED_AT, MemoryRating.GOOD);

  @Test
  void a_card_is_surely_recalled_on_the_day_of_its_review() {
    assertThat(MODEL.computeRetrievability(STABLE_FOR_TEN_DAYS, REVIEWED_AT)).isEqualTo(1);
  }

  @Test
  void an_instant_before_the_last_review_reads_as_its_day() {
    Instant twentyDaysBefore = REVIEWED_AT.minus(Duration.ofDays(20));

    assertThat(MODEL.computeRetrievability(STABLE_FOR_TEN_DAYS, twentyDaysBefore)).isEqualTo(1);
  }

  @Test
  void nine_cards_in_ten_are_recalled_once_the_days_equal_the_stability() {
    Instant tenDaysAfter = REVIEWED_AT.plus(Duration.ofDays(10));

    assertThat(MODEL.computeRetrievability(STABLE_FOR_TEN_DAYS, tenDaysAfter))
        .isCloseTo(0.9, within(1e-12));
  }
}
