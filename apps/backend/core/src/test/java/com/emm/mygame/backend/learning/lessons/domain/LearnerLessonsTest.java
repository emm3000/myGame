package com.emm.mygame.backend.learning.lessons.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.frames.domain.InMemoryFrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.LinkedText;
import com.emm.mygame.backend.learning.frames.domain.PlainSpan;
import com.emm.mygame.backend.learning.frames.domain.PlainText;
import com.emm.mygame.backend.learning.frames.domain.SupportedSpan;
import com.emm.mygame.backend.learning.frames.domain.UnsupportedSpan;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.learning.scaffold.domain.SupportLanguage;
import com.emm.mygame.backend.learning.scaffold.domain.SupportPlace;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LearnerLessonsTest {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));

  private static final WordSupport HOME_BESIDE =
      new WordSupport(SupportPlace.BESIDE, "hogar", SupportLanguage.ES);
  private static final WordSupport DINNER_BESIDE =
      new WordSupport(SupportPlace.BESIDE, "cena", SupportLanguage.ES);
  private static final WordSupport PLATE_BESIDE =
      new WordSupport(SupportPlace.BESIDE, "plato", SupportLanguage.ES);
  private static final WordSupport DINNER_ON_TAP =
      new WordSupport(SupportPlace.ON_TAP, "cena", SupportLanguage.ES);

  private final InMemoryLessonCatalog lessonCatalog = new InMemoryLessonCatalog();
  private final InMemoryBandCatalog bandCatalog = new InMemoryBandCatalog();
  private final InMemoryFrameCatalog frameCatalog = new InMemoryFrameCatalog();
  private final LearnerLessons learnerLessons =
      new LearnerLessons(
          lessonCatalog, bandCatalog, frameCatalog, new KeptWordRule(MemoryTerms.DEFAULT, 28_800));

  private final Lesson homeLesson =
      createLesson("lesson-1", createWord("word-1", "home", "hogar", "This is my home."));
  private final Lesson dinnerLesson =
      createLesson(
          "lesson-2",
          createWord("word-2", "dinner", "cena", "Come home for dinner"),
          createWord("word-3", "plate", "plato", "This is my plate."));

  @BeforeEach
  void teach_home_then_dinner_with_plate() {
    lessonCatalog.addLesson(homeLesson);
    lessonCatalog.addLesson(dinnerLesson);
    bandCatalog.addLesson(Band.ONE, "lesson-1");
    bandCatalog.addLesson(Band.TWO, "lesson-2");
    frameCatalog.addFrame(
        "word-2",
        new PlainText("Come "),
        new LinkedText("home", "word-1"),
        new PlainText(" for "),
        new LinkedText("dinner", "word-2"));
  }

  @Test
  void a_lesson_not_studied_names_its_words_with_their_help() {
    assertThat(learnerLessons.readLessons(newLearner()))
        .containsExactly(
            new LearnerLesson(
                homeLesson,
                false,
                false,
                List.of(new ShownWord("word-1", "home", WordStanding.NOT_STARTED, HOME_BESIDE)),
                1),
            new LearnerLesson(
                dinnerLesson,
                false,
                false,
                List.of(
                    new ShownWord("word-2", "dinner", WordStanding.NOT_STARTED, DINNER_BESIDE),
                    new ShownWord("word-3", "plate", WordStanding.NOT_STARTED, PLATE_BESIDE)),
                2));
  }

  @Test
  void a_reviewed_word_carries_its_standing_with_the_help_its_card_leaves() {
    assertThat(readDinnerLesson(learnerHolding(reviewedYesterday("word-2", 8))).words())
        .first()
        .isEqualTo(new ShownWord("word-2", "dinner", WordStanding.HOLD, DINNER_ON_TAP));
  }

  @Test
  void a_word_of_a_placed_out_band_shows_its_help_on_tap() {
    LearnerSnapshot placedOutOfBandTwo =
        createSnapshot(List.of(), List.of(), List.of(new PlacementScore(Band.TWO, 30, YESTERDAY)));

    assertThat(readDinnerLesson(placedOutOfBandTwo).words())
        .first()
        .isEqualTo(new ShownWord("word-2", "dinner", WordStanding.NOT_STARTED, DINNER_ON_TAP));
  }

  @Test
  void a_lesson_with_one_word_held_is_studied() {
    assertThat(learnerLessons.readLessons(learnerHolding(reviewedYesterday("word-2", 8))))
        .extracting(LearnerLesson::isStudied)
        .containsExactly(false, true);
  }

  @Test
  void the_words_with_no_card_are_counted_as_entering() {
    assertThat(readDinnerLesson(learnerHolding(reviewedYesterday("word-2", 8))).enteringWordCount())
        .isEqualTo(1);
  }

  @Test
  void a_retained_lesson_stays_retained_when_a_word_of_it_lapses() {
    LearnerSnapshot withALapsedWord =
        createSnapshot(List.of(lapsed("word-2")), List.of("lesson-2"), List.of());

    LearnerLesson lesson = readDinnerLesson(withALapsedWord);

    assertThat(lesson.isRetained()).isTrue();
    assertThat(lesson.words())
        .first()
        .extracting(LearnerWord::standing)
        .isEqualTo(WordStanding.RECALL);
  }

  @Test
  void a_lesson_is_not_retained_by_its_cards_alone() {
    LearnerSnapshot withEveryWordRetained =
        learnerHolding(provedYesterday("word-2"), provedYesterday("word-3"));

    assertThat(readDinnerLesson(withEveryWordRetained).isRetained()).isFalse();
  }

  @Test
  void a_word_kept_for_its_review_is_not_named_but_carries_its_help() {
    assertThat(readDinnerLesson(learnerHolding(dueToday("word-2"))).words())
        .containsExactly(
            new KeptWord("word-2", WordStanding.RECALL, DINNER_BESIDE),
            new ShownWord("word-3", "plate", WordStanding.NOT_STARTED, PLATE_BESIDE));
  }

  @Test
  void a_word_never_reviewed_carries_its_anchor_frame_with_no_help_on_itself() {
    assertThat(readDinnerLesson(learnerHolding(neverReviewed("word-2"))).words())
        .first()
        .isEqualTo(
            new UnreviewedWord(
                "word-2",
                "dinner",
                WordStanding.RECOGNIZE,
                DINNER_BESIDE,
                List.of(
                    new PlainSpan("Come "),
                    new SupportedSpan("home", "word-1", HOME_BESIDE),
                    new PlainSpan(" for "),
                    new UnsupportedSpan("dinner", "word-2"))));
  }

  private LearnerLesson readDinnerLesson(LearnerSnapshot snapshot) {
    return learnerLessons.readLessons(snapshot).getLast();
  }

  private static LearnerSnapshot newLearner() {
    return createSnapshot(List.of(), List.of(), List.of());
  }

  private static LearnerSnapshot learnerHolding(HeldCard... held) {
    return createSnapshot(List.of(held), List.of(), List.of());
  }

  private static LearnerSnapshot createSnapshot(
      List<HeldCard> cards, List<String> retainedLessonIds, List<PlacementScore> scores) {
    return new LearnerSnapshot(
        new StoredLearner(cards, retainedLessonIds, List.of(), scores, Scaffold.ES, 0), NOW);
  }

  private static HeldCard neverReviewed(String wordId) {
    return new HeldCard(wordId, new EnteredCard(YESTERDAY));
  }

  private static HeldCard dueToday(String wordId) {
    return reviewedYesterday(wordId, 1);
  }

  private static HeldCard reviewedYesterday(String wordId, double stabilityDays) {
    return new HeldCard(
        wordId, new CardInReview(YESTERDAY, createMemory(stabilityDays, MemoryRating.GOOD), false));
  }

  private static HeldCard provedYesterday(String wordId) {
    return new HeldCard(
        wordId, new CardInReview(YESTERDAY, createMemory(8, MemoryRating.GOOD), true));
  }

  private static HeldCard lapsed(String wordId) {
    return new HeldCard(
        wordId,
        new CardOnStep(
            YESTERDAY, StepPhase.RELEARNING, 0, createMemory(2, MemoryRating.AGAIN), false));
  }

  private static RecalledMemory createMemory(double stabilityDays, MemoryRating lastRating) {
    return new RecalledMemory(stabilityDays, 5, YESTERDAY, lastRating);
  }

  private static Lesson createLesson(String id, LessonWord... words) {
    return new Lesson(id, "At home", LessonTopic.DAY_TO_DAY, List.of(words));
  }

  private static LessonWord createWord(String id, String word, String gloss, String anchorFrame) {
    return new LessonWord(
        id,
        List.of(word, word + "s"),
        gloss,
        "what " + word + " means",
        new WordFrame(anchorFrame, anchorFrame.replace(word, "____")),
        List.of());
  }
}
