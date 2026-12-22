package com.emm.mygame.backend.learning.retention.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class KeptWordRuleTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-12-16T09:00:00Z");
  private static final Instant REVIEWED_AT = Instant.parse("2026-12-18T09:20:00Z");
  private static final Instant DUE_AT = Instant.parse("2026-12-19T09:20:00Z");
  private static final Instant MISSED_DUE_AT = Instant.parse("2026-12-18T09:30:00Z");
  private static final KeptWordRule RULE = new KeptWordRule(MemoryTerms.DEFAULT, 28_800);

  private static final HeldCard RECALLED_SCHOOL =
      new HeldCard(
          "school",
          new CardInReview(
              ENTERED_AT, new RecalledMemory(1, 5, REVIEWED_AT, MemoryRating.GOOD), false));

  private static final HeldCard MISSED_SCHOOL =
      new HeldCard(
          "school",
          new CardOnStep(
              ENTERED_AT,
              StepPhase.RELEARNING,
              0,
              new RecalledMemory(1, 5, REVIEWED_AT, MemoryRating.AGAIN),
              false));

  @Test
  void keeps_a_word_28_799_seconds_from_its_review() {
    assertThat(keptAt(DUE_AT.minusSeconds(28_799), RECALLED_SCHOOL)).containsExactly("school");
  }

  @Test
  void shows_a_word_28_800_seconds_from_its_review() {
    assertThat(keptAt(DUE_AT.minusSeconds(28_800), RECALLED_SCHOOL)).isEmpty();
  }

  @Test
  void shows_a_word_28_801_seconds_from_its_review() {
    assertThat(keptAt(DUE_AT.minusSeconds(28_801), RECALLED_SCHOOL)).isEmpty();
  }

  @Test
  void keeps_words_by_the_seconds_it_is_given() {
    var oneMinuteRule = new KeptWordRule(MemoryTerms.DEFAULT, 60);

    assertThat(oneMinuteRule.chooseKeptWordIds(List.of(RECALLED_SCHOOL), DUE_AT.minusSeconds(61)))
        .isEmpty();
  }

  @Test
  void shows_a_word_never_reviewed() {
    var neverReviewed = new HeldCard("school", new EnteredCard(ENTERED_AT));

    assertThat(keptAt(DUE_AT, neverReviewed)).isEmpty();
  }

  @Test
  void shows_a_missed_word_a_second_before_it_is_due() {
    assertThat(keptAt(MISSED_DUE_AT.minusSeconds(1), MISSED_SCHOOL)).isEmpty();
  }

  @Test
  void shows_a_missed_word_half_a_second_before_it_is_due() {
    assertThat(keptAt(MISSED_DUE_AT.minusMillis(500), MISSED_SCHOOL)).isEmpty();
  }

  @Test
  void keeps_a_missed_word_once_it_is_due() {
    assertThat(keptAt(MISSED_DUE_AT, MISSED_SCHOOL)).containsExactly("school");
  }

  private static Set<String> keptAt(Instant now, HeldCard held) {
    return RULE.chooseKeptWordIds(List.of(held), now);
  }
}
