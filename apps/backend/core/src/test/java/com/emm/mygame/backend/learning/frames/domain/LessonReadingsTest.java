package com.emm.mygame.backend.learning.frames.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.LessonNotFoundException;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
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

class LessonReadingsTest {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));

  private static final WordSupport DINNER_SUPPORT =
      new WordSupport(SupportPlace.BESIDE, "cena", SupportLanguage.ES);
  private static final WordSupport HOME_SUPPORT =
      new WordSupport(SupportPlace.BESIDE, "hogar", SupportLanguage.ES);

  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();
  private final InMemoryFrameCatalog frames = new InMemoryFrameCatalog();
  private final LessonReadings readings =
      new LessonReadings(lessons, bands, frames, new KeptWordRule(MemoryTerms.DEFAULT, 28_800));

  @BeforeEach
  void teach_home_then_dinner_with_plate() {
    lessons.addLesson(lessonOf("lesson-1", wordOf("word-1", "home", "hogar", "This is my home.")));
    lessons.addLesson(
        lessonOf(
            "lesson-2",
            wordOf("word-2", "dinner", "cena", "Come home for dinner"),
            wordOf("word-3", "plate", "plato", "This is my plate.")));
    bands.addLesson(Band.ONE, "lesson-1");
    bands.addLesson(Band.TWO, "lesson-2");
    frames.addFrame(
        "word-2",
        new PlainText("Come "),
        new LinkedText("home", "word-1"),
        new PlainText(" for "),
        new LinkedText("dinner", "word-2"));
  }

  @Test
  void refuses_a_lesson_the_curriculum_lacks() {
    assertThatThrownBy(() -> readings.readLesson("lesson-9", newLearner()))
        .isInstanceOf(LessonNotFoundException.class);
  }

  @Test
  void a_word_carries_its_support_with_its_anchor_frame() {
    assertThat(readings.readLesson("lesson-2", newLearner()).words())
        .first()
        .isEqualTo(
            new ReadableWord(
                "word-2",
                "dinner",
                DINNER_SUPPORT,
                List.of(
                    new PlainSpan("Come "),
                    new SupportedSpan("home", "word-1", HOME_SUPPORT),
                    new PlainSpan(" for "),
                    new UnsupportedSpan("dinner", "word-2"))));
  }

  @Test
  void a_lesson_never_studied_is_read_whole() {
    LessonReading reading = readings.readLesson("lesson-2", newLearner());

    assertThat(reading.lessonId()).isEqualTo("lesson-2");
    assertThat(reading.words())
        .extracting(ReadableWord::wordId)
        .containsExactly("word-2", "word-3");
    assertThat(reading.keptCount()).isZero();
  }

  @Test
  void a_word_kept_for_its_review_is_counted_in_place_of_being_named() {
    LessonReading reading = readings.readLesson("lesson-2", learnerHolding(dueToday("word-2")));

    assertThat(reading.words()).extracting(ReadableWord::wordId).containsExactly("word-3");
    assertThat(reading.keptCount()).isEqualTo(1);
  }

  @Test
  void a_word_with_a_stable_card_far_from_its_review_shows_its_support_on_tap() {
    assertThat(shownIn("lesson-2", learnerHolding(reviewedYesterday("word-2", 8))))
        .containsExactly(SupportPlace.ON_TAP, SupportPlace.BESIDE);
  }

  @Test
  void a_word_kept_in_another_lesson_is_not_counted() {
    assertThat(readings.readLesson("lesson-2", learnerHolding(dueToday("word-1"))).keptCount())
        .isZero();
  }

  @Test
  void the_words_of_a_placed_out_band_alone_show_their_support_on_tap() {
    LearnerSnapshot placedOutOfBandOne =
        snapshotOf(List.of(), List.of(new PlacementScore(Band.ONE, 30, YESTERDAY)));

    assertThat(shownIn("lesson-1", placedOutOfBandOne)).containsExactly(SupportPlace.ON_TAP);
    assertThat(shownIn("lesson-2", placedOutOfBandOne))
        .containsExactly(SupportPlace.BESIDE, SupportPlace.BESIDE);
  }

  private List<SupportPlace> shownIn(String lessonId, LearnerSnapshot snapshot) {
    return readings.readLesson(lessonId, snapshot).words().stream()
        .map(word -> word.support().shown())
        .toList();
  }

  private static LearnerSnapshot newLearner() {
    return snapshotOf(List.of(), List.of());
  }

  private static LearnerSnapshot learnerHolding(HeldCard held) {
    return snapshotOf(List.of(held), List.of());
  }

  private static LearnerSnapshot snapshotOf(List<HeldCard> cards, List<PlacementScore> scores) {
    return new LearnerSnapshot(
        new StoredLearner(cards, List.of(), List.of(), scores, Scaffold.ES, 0), NOW);
  }

  private static HeldCard dueToday(String wordId) {
    return reviewedYesterday(wordId, 1);
  }

  private static HeldCard reviewedYesterday(String wordId, double stabilityDays) {
    var memory = new RecalledMemory(stabilityDays, 5, YESTERDAY, MemoryRating.GOOD);
    return new HeldCard(wordId, new CardInReview(YESTERDAY, memory, false));
  }

  private static Lesson lessonOf(String id, LessonWord... words) {
    return new Lesson(id, "At home", LessonTopic.DAY_TO_DAY, List.of(words));
  }

  private static LessonWord wordOf(String id, String word, String gloss, String anchorFrame) {
    return new LessonWord(
        id,
        List.of(word, word + "s"),
        gloss,
        "what " + gloss + " means",
        new WordFrame(anchorFrame, anchorFrame.replace(word, "____")),
        List.of(new LaterFrame("lesson-2", new WordFrame("It is here.", "It is ____."))));
  }
}
