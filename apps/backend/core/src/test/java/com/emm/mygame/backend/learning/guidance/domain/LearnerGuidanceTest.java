package com.emm.mygame.backend.learning.guidance.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.frames.domain.InMemoryTextCatalog;
import com.emm.mygame.backend.learning.frames.domain.Text;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.reviews.domain.ReviewCalendar;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LearnerGuidanceTest {

  private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));
  private static final List<String> EVERY_WORD =
      List.of("home", "story", "child", "school", "clean up", "find out", "kitchen", "glass");

  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();
  private final InMemoryTextCatalog texts = new InMemoryTextCatalog();
  private final LearnerGuidance guidance =
      new LearnerGuidance(lessons, bands, texts, new ReviewCalendar(MemoryTerms.DEFAULT));

  @BeforeEach
  void teach_a_lesson_of_band_1_then_a_unit_lesson_then_one_of_band_2() {
    lessons.addLesson(lessonOf("lesson-1", "home", "story"));
    lessons.addLesson(lessonOf("lesson-2", "child", "school"));
    lessons.addLesson(lessonOf("lesson-3", "clean up", "find out"));
    lessons.addLesson(lessonOf("lesson-4", "kitchen", "glass"));
    bands.addLesson(Band.ONE, "lesson-2");
    bands.addLesson(Band.TWO, "lesson-4");
    texts.addText(textOf("lesson-1"));
    texts.addText(textOf("lesson-2"));
  }

  @Test
  void due_reviews_come_before_a_lesson_to_study() {
    LearnerNextStep step = nextStepWith(entered("home"), entered("story"), waiting("child"));

    assertThat(step)
        .isInstanceOfSatisfying(
            ReviewsDue.class,
            reviews -> {
              assertThat(reviews.dueCards().count()).isEqualTo(2);
              assertThat(reviews.dueCards().count(ReviewFormat.RECOGNITION)).isEqualTo(2);
              assertThat(reviews.readFirstLessonIds()).containsExactly("lesson-1");
              assertThat(reviews.lessonIdToStudy()).contains("lesson-2");
            });
  }

  @Test
  void a_review_is_the_next_step_at_its_due_instant() {
    assertThat(kindOf(nextStepWith(new HeldCard("home", new EnteredCard(NOW)))))
        .isEqualTo("reviews");
  }

  @Test
  void a_review_is_not_the_next_step_one_millisecond_before_its_due_instant() {
    var notYetDue = new HeldCard("home", new EnteredCard(NOW.plusMillis(1)));

    assertThat(kindOf(nextStepWith(notYetDue))).isEqualTo("lessonToStudy");
  }

  @Test
  void no_lesson_is_named_beside_the_reviews_once_every_word_holds_a_card() {
    HeldCard[] everyCard =
        EVERY_WORD.stream().map(LearnerGuidanceTest::entered).toArray(HeldCard[]::new);

    assertThat(nextStepWith(everyCard))
        .isInstanceOfSatisfying(
            ReviewsDue.class, reviews -> assertThat(reviews.lessonIdToStudy()).isEmpty());
  }

  @Test
  void a_new_learner_studies_the_first_lesson_with_no_text() {
    assertThat(nextStepWith())
        .isInstanceOfSatisfying(
            LessonToStudy.class,
            study -> {
              assertThat(study.lessonId()).isEqualTo("lesson-1");
              assertThat(study.newestText()).isEmpty();
            });
  }

  @Test
  void a_lesson_half_entered_is_still_the_one_to_study() {
    assertThat(lessonToStudyOf(nextStepWith(waiting("home")))).isEqualTo("lesson-1");
  }

  @Test
  void a_unit_lesson_is_studied_in_its_place() {
    LearnerNextStep step =
        nextStepWith(waiting("home"), waiting("story"), waiting("child"), waiting("school"));

    assertThat(lessonToStudyOf(step)).isEqualTo("lesson-3");
  }

  @Test
  void a_lesson_of_a_placed_out_band_is_not_the_one_to_study() {
    LearnerNextStep step =
        guidance.chooseNextStep(
            snapshotOf(
                List.of(new PlacementScore(Band.ONE, 30, YESTERDAY)),
                waiting("home"),
                waiting("story")));

    assertThat(lessonToStudyOf(step)).isEqualTo("lesson-3");
  }

  @Test
  void the_newest_open_text_comes_beside_the_lesson_to_study() {
    LearnerNextStep step = nextStepWith(waiting("home"), waiting("story"), waiting("child"));

    assertThat(step)
        .isInstanceOfSatisfying(
            LessonToStudy.class,
            study -> assertThat(study.newestText()).contains(textOf("lesson-2")));
  }

  @Test
  void a_learner_with_a_card_for_every_word_is_caught_up_with_the_newest_text() {
    HeldCard[] everyCard =
        EVERY_WORD.stream().map(LearnerGuidanceTest::waiting).toArray(HeldCard[]::new);

    assertThat(nextStepWith(everyCard))
        .isInstanceOfSatisfying(
            CaughtUp.class,
            caughtUp -> assertThat(caughtUp.newestText()).contains(textOf("lesson-2")));
  }

  @Test
  void the_texts_of_the_lessons_reached_are_open_while_reviews_are_due() {
    LearnerSnapshot reviewsDue = snapshotOf(List.of(), entered("home"), waiting("child"));

    assertThat(guidance.findOpenTexts(reviewsDue).newestFirst())
        .containsExactly(textOf("lesson-2"), textOf("lesson-1"));
  }

  private LearnerNextStep nextStepWith(HeldCard... cards) {
    return guidance.chooseNextStep(snapshotOf(List.of(), cards));
  }

  private static String kindOf(LearnerNextStep step) {
    return switch (step) {
      case ReviewsDue _ -> "reviews";
      case LessonToStudy _ -> "lessonToStudy";
      case CaughtUp _ -> "caughtUp";
    };
  }

  private static String lessonToStudyOf(LearnerNextStep step) {
    return switch (step) {
      case LessonToStudy study -> study.lessonId();
      case ReviewsDue _, CaughtUp _ -> "none, the step is " + kindOf(step);
    };
  }

  private static LearnerSnapshot snapshotOf(List<PlacementScore> scores, HeldCard... cards) {
    return new LearnerSnapshot(
        new StoredLearner(Arrays.asList(cards), List.of(), List.of(), scores, Scaffold.ES, 0), NOW);
  }

  private static HeldCard entered(String wordId) {
    return new HeldCard(wordId, new EnteredCard(YESTERDAY));
  }

  private static HeldCard waiting(String wordId) {
    var memory = new RecalledMemory(8, 5, YESTERDAY, MemoryRating.GOOD);
    return new HeldCard(wordId, new CardInReview(YESTERDAY, memory, false));
  }

  private static Text textOf(String fromLessonId) {
    return new Text(
        "text-of-" + fromLessonId,
        fromLessonId,
        "The Story of " + fromLessonId,
        List.of("I live in a little old house."));
  }

  private static Lesson lessonOf(String id, String... words) {
    return new Lesson(
        id,
        "At home",
        LessonTopic.DAY_TO_DAY,
        Stream.of(words).map(LearnerGuidanceTest::wordOf).toList());
  }

  private static LessonWord wordOf(String word) {
    return new LessonWord(
        word,
        List.of(word),
        "glosa",
        "a definition",
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }
}
