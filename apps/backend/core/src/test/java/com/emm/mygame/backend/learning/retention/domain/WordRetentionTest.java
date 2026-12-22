package com.emm.mygame.backend.learning.retention.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.CardReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class WordRetentionTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final Instant REVIEWED_AT = Instant.parse("2026-11-12T09:10:00Z");
  private static final MemoryCard ENTERED = new EnteredCard(ENTERED_AT);
  private static final MemoryCard RETAINED = new CardInReview(ENTERED_AT, memoryOf(7), true);
  private static final List<String> LESSON_WORD_IDS = List.of("home", "school", "work");

  @Test
  void a_word_with_no_card_is_not_started() {
    assertThat(new WordRetention(List.of()).findStanding("school"))
        .isEqualTo(WordStanding.NOT_STARTED);
  }

  @Test
  void a_word_never_reviewed_is_at_recognize() {
    assertThat(standingOf(ENTERED)).isEqualTo(WordStanding.RECOGNIZE);
  }

  @Test
  void a_word_on_a_learning_step_is_at_recognize() {
    var onLearningStep = new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 1, memoryOf(2.3065), false);

    assertThat(standingOf(onLearningStep)).isEqualTo(WordStanding.RECOGNIZE);
  }

  @Test
  void a_word_past_learning_under_7_days_is_at_recall() {
    assertThat(standingOf(inReview(6.99))).isEqualTo(WordStanding.RECALL);
  }

  @Test
  void a_word_at_7_days_with_no_proof_is_at_hold() {
    assertThat(standingOf(inReview(7))).isEqualTo(WordStanding.HOLD);
  }

  @Test
  void a_word_on_a_relearning_step_at_7_days_is_at_hold() {
    var onRelearningStep = new CardOnStep(ENTERED_AT, StepPhase.RELEARNING, 0, memoryOf(7), false);

    assertThat(standingOf(onRelearningStep)).isEqualTo(WordStanding.HOLD);
  }

  @Test
  void a_word_proved_at_7_days_is_retained() {
    assertThat(standingOf(RETAINED)).isEqualTo(WordStanding.RETAINED);
  }

  @Test
  void a_word_proved_under_7_days_is_not_retained() {
    var provedUnderSevenDays = new CardInReview(ENTERED_AT, memoryOf(6.99), true);

    assertThat(standingOf(provedUnderSevenDays)).isEqualTo(WordStanding.RECALL);
  }

  @Test
  void a_missed_review_ends_a_retained_word() {
    MemoryCard missed =
        new CardReview(MemoryTerms.DEFAULT)
            .reviewed(RETAINED, MemoryRating.AGAIN, Instant.parse("2026-11-23T09:10:00Z"));

    assertThat(standingOf(missed)).isEqualTo(WordStanding.RECALL);
  }

  @Test
  void counts_the_words_at_7_days_or_more_as_stable() {
    var retention =
        new WordRetention(
            List.of(
                new HeldCard("home", ENTERED),
                new HeldCard("school", inReview(6.99)),
                new HeldCard("work", inReview(7)),
                new HeldCard("money", RETAINED)));

    assertThat(retention.stableWordCount()).isEqualTo(2);
  }

  @Test
  void counts_only_the_proved_words_as_retained() {
    var retention =
        new WordRetention(
            List.of(new HeldCard("work", inReview(12)), new HeldCard("money", RETAINED)));

    assertThat(retention.retainedWordCount()).isEqualTo(1);
  }

  @Test
  void a_lesson_is_retained_when_every_word_held_of_it_is() {
    var retention =
        new WordRetention(
            List.of(
                new HeldCard("home", RETAINED),
                new HeldCard("school", RETAINED),
                new HeldCard("town", ENTERED)));

    assertThat(retention.isLessonRetained(LESSON_WORD_IDS)).isTrue();
  }

  @Test
  void a_lesson_waits_on_every_word_held_of_it() {
    var retention =
        new WordRetention(
            List.of(new HeldCard("home", RETAINED), new HeldCard("school", inReview(7))));

    assertThat(retention.isLessonRetained(LESSON_WORD_IDS)).isFalse();
  }

  @Test
  void a_lesson_with_no_word_held_is_not_retained() {
    var retention = new WordRetention(List.of(new HeldCard("town", RETAINED)));

    assertThat(retention.isLessonRetained(LESSON_WORD_IDS)).isFalse();
  }

  private static WordStanding standingOf(MemoryCard card) {
    return new WordRetention(List.of(new HeldCard("school", card))).findStanding("school");
  }

  private static MemoryCard inReview(double stability) {
    return new CardInReview(ENTERED_AT, memoryOf(stability), false);
  }

  private static RecalledMemory memoryOf(double stability) {
    return new RecalledMemory(stability, 2.0975, REVIEWED_AT, MemoryRating.GOOD);
  }
}
