package com.emm.mygame.backend.learning.reviews.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReviewLogEntryTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final Instant LAST_REVIEW_AT = Instant.parse("2026-11-12T09:10:00Z");
  private static final MemoryCard ENTERED = new EnteredCard(ENTERED_AT);
  private static final MemoryCard STABLE =
      new CardInReview(ENTERED_AT, recalledAt(LAST_REVIEW_AT), false);

  @Test
  void has_no_elapsed_days_for_a_first_review() {
    assertThat(entry(ENTERED, ENTERED_AT.plus(Duration.ofDays(3)), null).elapsedDays()).isEmpty();
  }

  @Test
  void counts_only_the_whole_days_since_the_last_review_of_a_card_in_review() {
    Instant justBeforeTheThirdDay = LAST_REVIEW_AT.plus(Duration.ofDays(3)).minusMillis(1);

    assertThat(entry(STABLE, justBeforeTheThirdDay, null).elapsedDays()).hasValue(2);
  }

  @Test
  void counts_the_whole_days_since_the_last_review_of_a_card_on_a_step() {
    var onStep =
        new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 1, recalledAt(LAST_REVIEW_AT), false);

    assertThat(entry(onStep, LAST_REVIEW_AT.plus(Duration.ofDays(1)), null).elapsedDays())
        .hasValue(1);
  }

  @Test
  void has_the_format_the_card_before_the_review_asked_for() {
    assertThat(entry(ENTERED, ENTERED_AT, null).format()).isEqualTo(ReviewFormat.RECOGNITION);
  }

  @Test
  void refuses_the_grade_of_a_sentence_for_a_review_of_another_format() {
    assertThatThrownBy(() -> entry(ENTERED, ENTERED_AT, SentenceGrade.CLOSE))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void refuses_a_card_after_the_review_that_was_never_reviewed() {
    var answer = new LoggedAnswer("school", null, false, null, null);

    assertThatThrownBy(() ->
            new ReviewLogEntry(
                new PlayerId(new UUID(0, 1)),
                "school",
                ENTERED_AT,
                answer,
                MemoryRating.GOOD,
                ENTERED,
                ENTERED))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void says_no_text_of_the_learner_when_it_is_printed() {
    var answer = new LoggedAnswer("my private answer", "my near miss", false, null, null);
    var entry =
        new ReviewLogEntry(
            new PlayerId(new UUID(0, 1)),
            "school",
            LAST_REVIEW_AT,
            answer,
            MemoryRating.GOOD,
            ENTERED,
            STABLE);

    assertThat(entry.toString()).doesNotContain("my private answer", "my near miss");
  }

  private static ReviewLogEntry entry(MemoryCard before, Instant reviewedAt, SentenceGrade grade) {
    return new ReviewLogEntry(
        new PlayerId(new UUID(0, 1)),
        "school",
        reviewedAt,
        new LoggedAnswer("school", null, false, null, grade),
        MemoryRating.GOOD,
        before,
        new CardInReview(ENTERED_AT, recalledAt(reviewedAt), false));
  }

  private static RecalledMemory recalledAt(Instant lastReviewAt) {
    return new RecalledMemory(10.971, 2.1043, lastReviewAt, MemoryRating.GOOD);
  }
}
