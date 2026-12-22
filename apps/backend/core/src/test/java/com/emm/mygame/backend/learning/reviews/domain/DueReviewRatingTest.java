package com.emm.mygame.backend.learning.reviews.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.InMemoryCardRepository;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.retention.domain.InMemoryRetainedLessonRepository;
import com.emm.mygame.backend.learning.retention.domain.NewlyRetainedLesson;
import com.emm.mygame.backend.learning.retention.domain.RetainedLesson;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DueReviewRatingTest {

  private static final PlayerId LEARNER = new PlayerId(new UUID(0, 1));
  private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");
  private static final Instant ENTERED_AT = NOW.minus(Duration.ofDays(30));
  private static final Lesson SCHOOL_LESSON = lessonOf("home", "school", "money");

  private static final MemoryCard RECOGNIZED = new EnteredCard(ENTERED_AT);
  private static final MemoryCard RECALLED = inReview(3, 4, false);
  private static final MemoryCard WRITTEN = inReview(8, 8, false);
  private static final MemoryCard RETAINED = inReview(20, 1, true);

  private final InMemoryCardRepository cards = new InMemoryCardRepository();
  private final InMemoryPendingReviewRepository pendingReviews =
      new InMemoryPendingReviewRepository();
  private final InMemoryReviewLog reviewLog = new InMemoryReviewLog();
  private final InMemoryRetainedLessonRepository retainedLessons =
      new InMemoryRetainedLessonRepository();
  private final DueReviewRating rating =
      new DueReviewRating(cards, pendingReviews, reviewLog, retainedLessons, MemoryTerms.DEFAULT);

  @Test
  void a_correct_answer_with_no_help_is_good() {
    assertThat(rate(RECOGNIZED, AnswerGrade.CORRECT).rating()).isEqualTo(MemoryRating.GOOD);
  }

  @Test
  void a_wrong_answer_is_again() {
    assertThat(rate(RECOGNIZED, AnswerGrade.WRONG).rating()).isEqualTo(MemoryRating.AGAIN);
  }

  @Test
  void a_missed_sentence_is_again() {
    assertThat(rate(WRITTEN, SentenceGrade.MISSED).rating()).isEqualTo(MemoryRating.AGAIN);
  }

  @Test
  void a_close_sentence_is_hard() {
    assertThat(rate(WRITTEN, SentenceGrade.CLOSE).rating()).isEqualTo(MemoryRating.HARD);
  }

  @Test
  void a_correct_answer_after_a_hint_is_hard() {
    keepPending("school", new PendingReview(true, null, null, null));

    assertThat(rate(WRITTEN, AnswerGrade.CORRECT).rating()).isEqualTo(MemoryRating.HARD);
  }

  @Test
  void a_correct_recall_after_a_near_miss_is_hard() {
    keepPending("school", new PendingReview(false, null, "shool", null));

    assertThat(rate(RECALLED, AnswerGrade.CORRECT).rating()).isEqualTo(MemoryRating.HARD);
  }

  @Test
  void a_correct_sentence_after_a_near_miss_is_good() {
    keepPending("school", new PendingReview(false, null, "shool", null));

    assertThat(rate(WRITTEN, AnswerGrade.CORRECT).rating()).isEqualTo(MemoryRating.GOOD);
  }

  @Test
  void the_rating_moves_the_card() {
    RatedReview rated = rate(RECALLED, AnswerGrade.CORRECT);

    MemoryCard moved =
        new CardReview(MemoryTerms.DEFAULT).reviewed(RECALLED, MemoryRating.GOOD, NOW);
    assertThat(rated.card()).isEqualTo(moved);
    assertThat(cards.findCards(LEARNER)).containsExactly(new HeldCard("school", moved));
  }

  @Test
  void the_rating_says_when_the_moved_card_is_due() {
    RatedReview rated = rate(RECOGNIZED, AnswerGrade.CORRECT);

    assertThat(rated.dueAt()).isEqualTo(NOW.plus(Duration.ofMinutes(10)));
  }

  @Test
  void the_rating_clears_what_waited_for_its_word_alone() {
    keepPending("school", PendingReview.fresh());
    keepPending("home", PendingReview.fresh());

    rate(RECALLED, AnswerGrade.CORRECT);

    assertThat(pendingReviews.findPendingReviews(LEARNER)).containsOnlyKeys("home");
  }

  @Test
  void the_log_keeps_the_answer_with_the_help_it_had() {
    keepPending("school", new PendingReview(true, "I walk to ____.", "shool", null));

    RatedReview rated = rate(RECALLED, AnswerGrade.CORRECT);

    var answer = new LoggedAnswer("my answer", "shool", true, "I walk to ____.", null);
    assertThat(reviewLog.entries())
        .usingRecursiveFieldByFieldElementComparator()
        .containsExactly(
            new ReviewLogEntry(
                LEARNER, "school", NOW, answer, MemoryRating.HARD, RECALLED, rated.card()));
  }

  @Test
  void the_log_keeps_the_grade_the_learner_gave_a_sentence() {
    rate(WRITTEN, SentenceGrade.CLOSE);

    assertThat(reviewLog.entries())
        .singleElement()
        .extracting(entry -> entry.answer().sentenceGrade())
        .isEqualTo(Optional.of(SentenceGrade.CLOSE));
  }

  @Test
  void the_counts_hold_the_card_the_rating_moved() {
    RatedReview rated =
        rateSchoolAmong(
            List.of(
                new HeldCard("home", RETAINED),
                new HeldCard("money", WRITTEN),
                new HeldCard("school", WRITTEN)),
            AnswerGrade.WRONG);

    assertThat(rated.stableWordCount()).isEqualTo(2);
    assertThat(rated.retainedWordCount()).isEqualTo(1);
  }

  @Test
  void the_last_word_of_a_lesson_retains_it_at_the_instant_of_its_review() {
    RatedReview rated =
        rateSchoolAmong(
            List.of(new HeldCard("home", RETAINED), new HeldCard("school", WRITTEN)),
            AnswerGrade.CORRECT);

    assertThat(rated.retainedWordCount()).isEqualTo(2);
    assertThat(rated.retainedLesson()).map(NewlyRetainedLesson::lessonId).contains("lesson-1");
    assertThat(retainedLessons.findRetainedLessons(LEARNER))
        .containsExactly(new RetainedLesson("lesson-1", NOW));
  }

  @Test
  void a_retained_lesson_names_its_held_words_in_the_order_it_teaches_them() {
    RatedReview rated =
        rateSchoolAmong(
            List.of(
                new HeldCard("castle", RECALLED),
                new HeldCard("school", WRITTEN),
                new HeldCard("home", RETAINED)),
            AnswerGrade.CORRECT);

    assertThat(rated.retainedLesson())
        .map(NewlyRetainedLesson::words)
        .contains(List.of("the home", "the school"));
  }

  @Test
  void a_lesson_with_a_held_word_not_yet_retained_is_not_retained() {
    RatedReview rated =
        rateSchoolAmong(
            List.of(new HeldCard("home", RECALLED), new HeldCard("school", WRITTEN)),
            AnswerGrade.CORRECT);

    assertThat(rated.retainedLesson()).isEmpty();
    assertThat(retainedLessons.findRetainedLessons(LEARNER)).isEmpty();
  }

  @Test
  void a_lesson_already_retained_is_not_told_again() {
    var retainedBefore = new RetainedLesson("lesson-1", NOW.minus(Duration.ofDays(9)));
    retainedLessons.addIfAbsent(LEARNER, retainedBefore);

    RatedReview rated = rate(WRITTEN, AnswerGrade.CORRECT);

    assertThat(rated.retainedWordCount()).isEqualTo(1);
    assertThat(rated.retainedLesson()).isEmpty();
    assertThat(retainedLessons.findRetainedLessons(LEARNER)).containsExactly(retainedBefore);
  }

  private RatedReview rate(MemoryCard card, ReviewGrade grade) {
    return rateSchoolAmong(List.of(new HeldCard("school", card)), grade);
  }

  private RatedReview rateSchoolAmong(List<HeldCard> held, ReviewGrade grade) {
    cards.saveAll(LEARNER, held);
    HeldCard school =
        held.stream().filter(card -> card.wordId().equals("school")).findFirst().orElseThrow();
    var review = new DueReview(new TaughtWord(SCHOOL_LESSON, wordOf("school")), school, held);
    return rating.rate(LEARNER, review, "my answer", grade, NOW);
  }

  private void keepPending(String wordId, PendingReview pending) {
    pendingReviews.saveAll(LEARNER, Map.of(wordId, pending));
  }

  private static MemoryCard inReview(double stability, long daysSinceReview, boolean isRetained) {
    var memory =
        new RecalledMemory(
            stability, 5, NOW.minus(Duration.ofDays(daysSinceReview)), MemoryRating.GOOD);
    return new CardInReview(ENTERED_AT, memory, isRetained);
  }

  private static Lesson lessonOf(String... wordIds) {
    return new Lesson(
        "lesson-1",
        "At school",
        LessonTopic.DAY_TO_DAY,
        Stream.of(wordIds).map(DueReviewRatingTest::wordOf).toList());
  }

  private static LessonWord wordOf(String wordId) {
    return new LessonWord(
        wordId,
        List.of("the " + wordId, wordId),
        "glosa",
        "a definition",
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }
}
