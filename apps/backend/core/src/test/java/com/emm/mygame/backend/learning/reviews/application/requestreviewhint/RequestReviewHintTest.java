package com.emm.mygame.backend.learning.reviews.application.requestreviewhint;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.InMemoryCardRepository;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewAdmission;
import com.emm.mygame.backend.learning.reviews.domain.HintOnRecognitionException;
import com.emm.mygame.backend.learning.reviews.domain.InMemoryPendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.ReviewException;
import com.emm.mygame.backend.learning.reviews.domain.ReviewNotDueException;
import com.emm.mygame.backend.learning.reviews.domain.SentenceAwaitingGradeException;
import com.emm.mygame.backend.learning.reviews.domain.UnknownWordException;
import com.emm.mygame.backend.learning.reviews.domain.WordNotHeldException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequestReviewHintTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");
  private static final MemoryCard DUE_RECALL = inReview(1, NOW.minus(Duration.ofDays(1)));

  private static final MemoryCard DUE_SENTENCE = inReview(7, NOW.minus(Duration.ofDays(7)));
  private static final PendingReview SENTENCE_TYPED =
      new PendingReview(false, "I walk to ____ every day.", null, "I walk school every days");

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryCardRepository cards = new InMemoryCardRepository();
  private final InMemoryPendingReviewRepository pendingReviews =
      new InMemoryPendingReviewRepository();

  @Test
  void a_word_is_hinted_with_its_first_letter_and_its_letter_count() {
    teach("school", "school");
    hold("school", DUE_RECALL);

    assertThat(hint("school").words()).containsExactly(new WordHint("s", 6));
  }

  @Test
  void a_unit_is_hinted_word_by_word() {
    teach("give-up", "give up");
    hold("give-up", DUE_RECALL);

    assertThat(hint("give-up").words()).containsExactly(new WordHint("g", 4), new WordHint("u", 2));
  }

  @Test
  void a_letter_outside_the_basic_plane_is_one_letter() {
    teach("deseret", "\uD801\uDC28bc");
    hold("deseret", DUE_RECALL);

    assertThat(hint("deseret").words()).containsExactly(new WordHint("\uD801\uDC28", 3));
  }

  @Test
  void a_form_is_normalized_before_its_letters_are_counted() {
    teach("elan", " E\u0301lan  Vital ");
    hold("elan", DUE_RECALL);

    assertThat(hint("elan").words())
        .containsExactly(new WordHint("\u00E9", 4), new WordHint("v", 5));
  }

  @Test
  void a_hint_marks_the_review_as_hinted() {
    teach("school", "school");
    hold("school", DUE_RECALL);

    hint("school");

    assertThatAnaWaitsOn("school", new PendingReview(true, null, null, null));
  }

  @Test
  void a_hint_keeps_the_frame_the_review_showed() {
    teach("school", "school");
    hold("school", DUE_RECALL);
    waitOn("school", new PendingReview(false, "My ____ is new.", null, null));

    hint("school");

    assertThatAnaWaitsOn("school", new PendingReview(true, "My ____ is new.", null, null));
  }

  @Test
  void a_hint_keeps_the_near_miss_already_waiting() {
    teach("school", "school");
    hold("school", DUE_RECALL);
    waitOn("school", new PendingReview(false, null, "scool", null));

    hint("school");

    assertThatAnaWaitsOn("school", new PendingReview(true, null, "scool", null));
  }

  @Test
  void a_recognition_is_never_hinted() {
    teach("school", "school");
    hold("school", new EnteredCard(NOW));

    assertThatThrownBy(() -> hint("school")).isInstanceOf(HintOnRecognitionException.class);
  }

  @Test
  void a_hint_refused_on_a_recognition_marks_nothing() {
    teach("school", "school");
    hold("school", new EnteredCard(NOW));

    assertThatThrownBy(() -> hint("school")).isInstanceOf(ReviewException.class);
    assertThat(pendingReviews.find(ANA, "school")).isEmpty();
  }

  @Test
  void a_hint_is_refused_while_a_typed_sentence_waits_for_its_grade() {
    teach("school", "school");
    hold("school", DUE_SENTENCE);
    waitOn("school", SENTENCE_TYPED);

    assertThatThrownBy(() -> hint("school")).isInstanceOf(SentenceAwaitingGradeException.class);
  }

  @Test
  void a_hint_refused_while_a_sentence_waits_leaves_it_as_it_was() {
    teach("school", "school");
    hold("school", DUE_SENTENCE);
    waitOn("school", SENTENCE_TYPED);

    assertThatThrownBy(() -> hint("school")).isInstanceOf(ReviewException.class);
    assertThatAnaWaitsOn("school", SENTENCE_TYPED);
  }

  @Test
  void a_recognition_is_refused_before_a_waiting_sentence() {
    teach("school", "school");
    hold("school", new EnteredCard(NOW));
    waitOn("school", SENTENCE_TYPED);

    assertThatThrownBy(() -> hint("school")).isInstanceOf(HintOnRecognitionException.class);
  }

  @Test
  void a_sentence_recall_is_hinted_as_a_recall_is() {
    teach("school", "school");
    hold("school", DUE_SENTENCE);

    assertThat(hint("school").words()).containsExactly(new WordHint("s", 6));
  }

  @Test
  void a_word_no_lesson_teaches_is_refused_as_unknown() {
    hold("school", DUE_RECALL);

    assertThatThrownBy(() -> hint("school")).isInstanceOf(UnknownWordException.class);
  }

  @Test
  void a_word_the_learner_holds_no_card_of_is_refused() {
    teach("school", "school");

    assertThatThrownBy(() -> hint("school")).isInstanceOf(WordNotHeldException.class);
  }

  @Test
  void a_review_not_yet_due_is_refused() {
    teach("school", "school");
    hold("school", inReview(1, NOW.minus(Duration.ofDays(1)).plusMillis(1)));

    assertThatThrownBy(() -> hint("school")).isInstanceOf(ReviewNotDueException.class);
  }

  @Test
  void a_hint_refused_before_the_review_is_due_marks_nothing() {
    teach("school", "school");
    hold("school", inReview(1, NOW.minus(Duration.ofDays(1)).plusMillis(1)));

    assertThatThrownBy(() -> hint("school")).isInstanceOf(ReviewException.class);
    assertThat(pendingReviews.find(ANA, "school")).isEmpty();
  }

  @Test
  void a_second_hint_answers_what_the_first_did() {
    teach("school", "school");
    hold("school", DUE_RECALL);

    ReviewHint first = hint("school");
    ReviewHint second = hint("school");

    assertThat(second).isEqualTo(first);
  }

  @Test
  void a_second_hint_stores_what_the_first_did() {
    teach("school", "school");
    hold("school", DUE_RECALL);
    waitOn("school", new PendingReview(false, "My ____ is new.", "scool", null));

    hint("school");
    hint("school");

    assertThatAnaWaitsOn("school", new PendingReview(true, "My ____ is new.", "scool", null));
  }

  private void teach(String wordId, String form) {
    var word =
        new LessonWord(
            wordId,
            List.of(form),
            "glosa",
            "a definition",
            new WordFrame("It is here.", "It is ____."),
            List.of());
    lessons.addLesson(
        new Lesson("lesson-of-" + wordId, "At school", LessonTopic.DAY_TO_DAY, List.of(word)));
  }

  private void hold(String wordId, MemoryCard card) {
    cards.saveAll(ANA, List.of(new HeldCard(wordId, card)));
  }

  private void waitOn(String wordId, PendingReview pending) {
    pendingReviews.saveAll(ANA, Map.of(wordId, pending));
  }

  private void assertThatAnaWaitsOn(String wordId, PendingReview expected) {
    assertThat(pendingReviews.find(ANA, wordId))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(expected);
  }

  private static MemoryCard inReview(double stability, Instant lastReviewAt) {
    var memory = new RecalledMemory(stability, 5, lastReviewAt, MemoryRating.GOOD);
    return new CardInReview(lastReviewAt.minus(Duration.ofDays(3)), memory, false);
  }

  private ReviewHint hint(String wordId) {
    var requestReviewHint =
        new RequestReviewHint(
            players,
            new DueReviewAdmission(lessons, cards, MemoryTerms.DEFAULT),
            pendingReviews,
            Clock.fixed(NOW, ZoneOffset.UTC));
    return requestReviewHint.execute(new RequestReviewHintCommand(ANA, wordId));
  }
}
