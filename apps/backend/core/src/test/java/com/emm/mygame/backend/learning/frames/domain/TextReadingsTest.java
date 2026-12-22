package com.emm.mygame.backend.learning.frames.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.TextNotFoundException;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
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

class TextReadingsTest {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));

  private static final HeldCard HOME_HELD = reviewedYesterday("word-1", 8);
  private static final HeldCard DINNER_DUE = reviewedYesterday("word-2", 1);

  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();
  private final InMemoryTextCatalog texts = new InMemoryTextCatalog();
  private final TextReadings readings = new TextReadings(lessons, bands, texts);

  @BeforeEach
  void write_a_text_of_each_lesson() {
    lessons.addLesson(lessonOf("lesson-1", "word-1", "home", "hogar"));
    lessons.addLesson(lessonOf("lesson-2", "word-2", "dinner", "cena"));
    bands.addLesson(Band.ONE, "lesson-1");
    bands.addLesson(Band.TWO, "lesson-2");
    texts.addText(new Text("text-1", "lesson-1", "Home", List.of("I like it here.")));
    texts.addText(
        new Text("text-2", "lesson-2", "After Dinner", List.of("We had dinner.", "I went home.")));
    texts.linkSentence(
        "text-2", new PlainText("We had "), new LinkedText("dinner", "word-2"), new PlainText("."));
    texts.linkSentence(
        "text-2", new PlainText("I went "), new LinkedText("home", "word-1"), new PlainText("."));
  }

  @Test
  void refuses_a_text_the_content_lacks() {
    assertThatThrownBy(() -> readings.readText("text-9", learnerHolding(HOME_HELD, DINNER_DUE)))
        .isInstanceOf(TextNotFoundException.class);
  }

  @Test
  void refuses_a_text_the_stage_has_not_reached() {
    assertThatThrownBy(() -> readings.readText("text-2", learnerHolding(HOME_HELD)))
        .isInstanceOf(TextNotFoundException.class);
  }

  @Test
  void every_sentence_is_read_in_order_with_the_support_of_each_card_word() {
    var dinnerSupport = new WordSupport(SupportPlace.BESIDE, "cena", SupportLanguage.ES);
    var homeSupport = new WordSupport(SupportPlace.ON_TAP, "hogar", SupportLanguage.ES);

    assertThat(readings.readText("text-2", learnerHolding(HOME_HELD, DINNER_DUE)))
        .isEqualTo(
            new TextReading(
                "text-2",
                "After Dinner",
                List.of(
                    List.of(
                        new PlainSpan("We had "),
                        new SupportedSpan("dinner", "word-2", dinnerSupport),
                        new PlainSpan(".")),
                    List.of(
                        new PlainSpan("I went "),
                        new SupportedSpan("home", "word-1", homeSupport),
                        new PlainSpan(".")))));
  }

  @Test
  void a_placed_out_band_opens_its_text_with_the_words_support_on_tap() {
    texts.linkSentence(
        "text-1",
        new PlainText("I like it "),
        new LinkedText("here", "word-1"),
        new PlainText("."));
    LearnerSnapshot placedOutOfBandOne =
        snapshotOf(List.of(), List.of(new PlacementScore(Band.ONE, 30, YESTERDAY)));

    assertThat(readings.readText("text-1", placedOutOfBandOne).sentences())
        .containsExactly(
            List.of(
                new PlainSpan("I like it "),
                new SupportedSpan(
                    "here",
                    "word-1",
                    new WordSupport(SupportPlace.ON_TAP, "hogar", SupportLanguage.ES)),
                new PlainSpan(".")));
  }

  private static LearnerSnapshot learnerHolding(HeldCard... held) {
    return snapshotOf(List.of(held), List.of());
  }

  private static LearnerSnapshot snapshotOf(List<HeldCard> cards, List<PlacementScore> scores) {
    return new LearnerSnapshot(
        new StoredLearner(cards, List.of(), List.of(), scores, Scaffold.ES, 0), NOW);
  }

  private static HeldCard reviewedYesterday(String wordId, double stabilityDays) {
    var memory = new RecalledMemory(stabilityDays, 5, YESTERDAY, MemoryRating.GOOD);
    return new HeldCard(wordId, new CardInReview(YESTERDAY, memory, false));
  }

  private static Lesson lessonOf(String id, String wordId, String word, String gloss) {
    return new Lesson(
        id,
        "At home",
        LessonTopic.DAY_TO_DAY,
        List.of(
            new LessonWord(
                wordId,
                List.of(word),
                gloss,
                "what " + gloss + " means",
                new WordFrame("It is here.", "It is ____."),
                List.of())));
  }
}
