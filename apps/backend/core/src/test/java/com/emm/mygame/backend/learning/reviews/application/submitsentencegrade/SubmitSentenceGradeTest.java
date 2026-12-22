package com.emm.mygame.backend.learning.reviews.application.submitsentencegrade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.InMemoryCardRepository;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.retention.domain.InMemoryRetainedLessonRepository;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewAdmission;
import com.emm.mygame.backend.learning.reviews.domain.DueReviewRating;
import com.emm.mygame.backend.learning.reviews.domain.InMemoryPendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.InMemoryReviewLog;
import com.emm.mygame.backend.learning.reviews.domain.NoSentenceToGradeException;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.ReviewNotDueException;
import com.emm.mygame.backend.learning.reviews.domain.SentenceGrade;
import com.emm.mygame.backend.learning.reviews.domain.UnknownWordException;
import com.emm.mygame.backend.learning.reviews.domain.WordNotHeldException;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SubmitSentenceGradeTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant ENTERED_AT = Instant.parse("2026-11-01T09:00:00Z");
  private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");

  private static final String SCHOOL = "word-7";
  private static final String FRAME = "We go to ____.";
  private static final String TYPED = " We go school.";
  private static final MemoryCard WRITTEN = reviewedDaysAgo(8, 7);
  private static final MemoryCard RECALLED = reviewedDaysAgo(8, 1);

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryCardRepository cards = new InMemoryCardRepository();
  private final InMemoryPendingReviewRepository pendingReviews =
      new InMemoryPendingReviewRepository();
  private final InMemoryReviewLog reviewLog = new InMemoryReviewLog();
  private final InMemoryRetainedLessonRepository retainedLessons =
      new InMemoryRetainedLessonRepository();

  @BeforeEach
  void teach_ana_one_word() {
    teachAnaUnder(Scaffold.ES);
    var school =
        new LessonWord(
            SCHOOL,
            List.of("school", "the school"),
            "escuela",
            "a place where children learn",
            new WordFrame("We go to school.", FRAME),
            List.of());
    lessons.addLesson(
        new Lesson("lesson-4", "A day at school", LessonTopic.DAY_TO_DAY, List.of(school)));
  }

  @Test
  void a_word_no_lesson_teaches_is_refused_as_unknown() {
    assertThatThrownBy(() -> grade("word-999", SentenceGrade.CLOSE))
        .isInstanceOf(UnknownWordException.class);
  }

  @Test
  void a_word_the_learner_holds_no_card_of_is_refused() {
    assertThatThrownBy(() -> grade(SentenceGrade.CLOSE)).isInstanceOf(WordNotHeldException.class);
  }

  @Test
  void a_review_not_yet_due_is_refused_before_its_sentence_is_looked_for() {
    hold(reviewedDaysAgo(1, 7));

    assertThatThrownBy(() -> grade(SentenceGrade.CLOSE)).isInstanceOf(ReviewNotDueException.class);
  }

  @Test
  void a_grade_is_refused_when_nothing_waits() {
    hold(WRITTEN);

    assertThatThrownBy(() -> grade(SentenceGrade.CLOSE))
        .isInstanceOf(NoSentenceToGradeException.class);
  }

  @Test
  void a_grade_is_refused_when_the_frame_was_shown_and_no_sentence_typed() {
    hold(WRITTEN);
    keepWaiting(new PendingReview(true, FRAME, null, null));

    assertThatThrownBy(() -> grade(SentenceGrade.CLOSE))
        .isInstanceOf(NoSentenceToGradeException.class);
  }

  @Test
  void a_grade_of_a_word_recalled_alone_is_refused() {
    hold(RECALLED);
    keepWaiting(new PendingReview(false, FRAME, "schol", null));

    assertThatThrownBy(() -> grade(SentenceGrade.MISSED))
        .isInstanceOf(NoSentenceToGradeException.class);
  }

  @Test
  void a_close_sentence_is_hard() {
    keepSentenceWaiting();

    assertThat(grade(SentenceGrade.CLOSE).answer().rated().rating()).isEqualTo(MemoryRating.HARD);
  }

  @Test
  void a_missed_word_is_again() {
    keepSentenceWaiting();

    assertThat(grade(SentenceGrade.MISSED).answer().rated().rating()).isEqualTo(MemoryRating.AGAIN);
  }

  @ParameterizedTest
  @EnumSource
  void a_graded_sentence_names_its_grade(SentenceGrade grade) {
    keepSentenceWaiting();

    assertThat(grade(grade).grade()).isEqualTo(grade);
  }

  @ParameterizedTest
  @EnumSource
  void the_sentence_is_logged_as_it_was_typed_with_its_grade(SentenceGrade grade) {
    keepSentenceWaiting();

    grade(grade);

    assertThat(reviewLog.entries())
        .singleElement()
        .satisfies(entry -> {
          assertThat(entry.answer().text()).isEqualTo(TYPED);
          assertThat(entry.answer().sentenceGrade()).contains(grade);
        });
  }

  @Test
  void a_graded_sentence_no_longer_waits() {
    keepSentenceWaiting();

    grade(SentenceGrade.CLOSE);

    assertThat(pendingReviews.find(ANA, SCHOOL)).isEmpty();
  }

  @Test
  void a_sentence_is_graded_once() {
    keepSentenceWaiting();
    grade(SentenceGrade.CLOSE);

    assertThatThrownBy(() -> grade(SentenceGrade.MISSED)).isInstanceOf(ReviewNotDueException.class);
  }

  @Test
  void a_grade_shows_the_word_in_its_first_form() {
    keepSentenceWaiting();

    assertThat(grade(SentenceGrade.CLOSE).answer().word()).isEqualTo("school");
  }

  @Test
  void a_grade_shows_the_gloss_under_a_spanish_scaffold() {
    keepSentenceWaiting();

    assertThat(grade(SentenceGrade.CLOSE).answer().meaning()).isEqualTo("escuela");
  }

  @Test
  void a_grade_shows_the_definition_under_no_scaffold() {
    teachAnaUnder(Scaffold.NONE);
    keepSentenceWaiting();

    assertThat(grade(SentenceGrade.CLOSE).answer().meaning())
        .isEqualTo("a place where children learn");
  }

  @ParameterizedTest
  @EnumSource
  void a_graded_sentence_never_retains_its_lesson(SentenceGrade grade) {
    keepSentenceWaiting();

    assertThat(grade(grade).answer().rated().retainedLesson()).isEmpty();
    assertThat(retainedLessons.findRetainedLessons(ANA)).isEmpty();
  }

  private void teachAnaUnder(Scaffold scaffold) {
    players.register(new Player(ANA, "ana@example.com", scaffold, 0, null));
  }

  private void hold(MemoryCard card) {
    cards.saveAll(ANA, List.of(new HeldCard(SCHOOL, card)));
  }

  private void keepWaiting(PendingReview pending) {
    pendingReviews.saveAll(ANA, Map.of(SCHOOL, pending));
  }

  private void keepSentenceWaiting() {
    hold(WRITTEN);
    keepWaiting(new PendingReview(false, FRAME, null, TYPED));
  }

  private GradedSentence grade(SentenceGrade grade) {
    return grade(SCHOOL, grade);
  }

  private GradedSentence grade(String wordId, SentenceGrade grade) {
    var submitSentenceGrade =
        new SubmitSentenceGrade(
            players,
            new DueReviewAdmission(lessons, cards, MemoryTerms.DEFAULT),
            pendingReviews,
            new DueReviewRating(
                cards, pendingReviews, reviewLog, retainedLessons, MemoryTerms.DEFAULT),
            Clock.fixed(NOW, ZoneOffset.UTC));
    return submitSentenceGrade.execute(new SubmitSentenceGradeCommand(ANA, wordId, grade));
  }

  private static CardInReview reviewedDaysAgo(int days, double stability) {
    var memory =
        new RecalledMemory(stability, 5, NOW.minus(Duration.ofDays(days)), MemoryRating.GOOD);
    return new CardInReview(ENTERED_AT, memory, false);
  }
}
