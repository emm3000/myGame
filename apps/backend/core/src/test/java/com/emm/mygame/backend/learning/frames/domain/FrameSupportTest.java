package com.emm.mygame.backend.learning.frames.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.learning.scaffold.domain.SupportLanguage;
import com.emm.mygame.backend.learning.scaffold.domain.SupportPlace;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupportRule;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FrameSupportTest {

  private static final Lesson HOME_LESSON =
      new Lesson(
          "lesson-1",
          "At home",
          LessonTopic.DAY_TO_DAY,
          List.of(
              wordOf("word-2", "new", "nuevo", "made a short time ago"),
              wordOf("word-1", "home", "hogar", "the place where you live")));
  private static final Lesson TOWN_LESSON =
      new Lesson(
          "lesson-2",
          "Around town",
          LessonTopic.DAY_TO_DAY,
          List.of(wordOf("word-3", "town", "pueblo", "a small city")));

  private static final List<FrameToken> HOME_FRAME =
      List.of(
          new PlainText("We have a new "),
          new LinkedText("home", "word-1"),
          new PlainText(" in this "),
          new LinkedText("town", "word-3"),
          new PlainText("."));

  private static final Withholding NOTHING_WITHHELD = (_, _) -> false;

  private static final WordSupport HOME_SUPPORT =
      new WordSupport(SupportPlace.BESIDE, "hogar", SupportLanguage.ES);
  private static final WordSupport TOWN_SUPPORT =
      new WordSupport(SupportPlace.ON_TAP, "pueblo", SupportLanguage.ES);

  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();

  @BeforeEach
  void teach_home_and_town() {
    lessons.addLesson(HOME_LESSON);
    lessons.addLesson(TOWN_LESSON);
  }

  @Test
  void each_card_word_carries_its_own_support() {
    assertThat(spansOf(HOME_FRAME, NOTHING_WITHHELD))
        .containsExactly(
            new PlainSpan("We have a new "),
            new SupportedSpan("home", "word-1", HOME_SUPPORT),
            new PlainSpan(" in this "),
            new SupportedSpan("town", "word-3", TOWN_SUPPORT),
            new PlainSpan("."));
  }

  @Test
  void the_read_word_is_withheld_while_the_others_stay_linked() {
    assertThat(spansOf(HOME_FRAME, (wordId, _) -> wordId.equals("word-1")))
        .containsExactly(
            new PlainSpan("We have a new "),
            new UnsupportedSpan("home", "word-1"),
            new PlainSpan(" in this "),
            new SupportedSpan("town", "word-3", TOWN_SUPPORT),
            new PlainSpan("."));
  }

  @Test
  void a_word_is_withheld_by_what_its_support_says() {
    assertThat(spansOf(HOME_FRAME, (_, support) -> support.text().equals("pueblo")))
        .contains(
            new SupportedSpan("home", "word-1", HOME_SUPPORT),
            new UnsupportedSpan("town", "word-3"));
  }

  @Test
  void a_word_no_lesson_teaches_has_no_support() {
    List<FrameToken> riverFrame = List.of(new PlainText("Our "), new LinkedText("river", "word-9"));

    assertThat(spansOf(riverFrame, NOTHING_WITHHELD))
        .containsExactly(new PlainSpan("Our "), new UnsupportedSpan("river", "word-9"));
  }

  @Test
  void a_supported_span_is_of_its_own_word_alone() {
    var town = new SupportedSpan("town", "word-3", TOWN_SUPPORT);

    assertThat(List.of(town.isOfWord("word-3"), town.isOfWord("word-1")))
        .containsExactly(true, false);
  }

  @Test
  void an_unsupported_span_is_of_its_own_word_alone() {
    var town = new UnsupportedSpan("town", "word-3");

    assertThat(List.of(town.isOfWord("word-3"), town.isOfWord("word-1")))
        .containsExactly(true, false);
  }

  @Test
  void a_plain_span_is_of_no_word() {
    assertThat(new PlainSpan("town").isOfWord("town")).isFalse();
  }

  private List<FrameSpan> spansOf(List<FrameToken> tokens, Withholding withholding) {
    var townPlacedOut = new WordSupportRule(List.of(), TOWN_LESSON::equals, Scaffold.ES);
    return new FrameSupport(lessons, townPlacedOut).buildSpans(tokens, withholding);
  }

  private static LessonWord wordOf(String id, String word, String gloss, String definition) {
    return new LessonWord(
        id,
        List.of(word),
        gloss,
        definition,
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }
}
