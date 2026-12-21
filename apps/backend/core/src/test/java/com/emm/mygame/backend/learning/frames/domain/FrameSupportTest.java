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
              wordOf("new", "nuevo", "made a short time ago"),
              wordOf("home", "hogar", "the place where you live")));
  private static final Lesson TOWN_LESSON =
      new Lesson(
          "lesson-2",
          "Around town",
          LessonTopic.DAY_TO_DAY,
          List.of(wordOf("town", "pueblo", "a small city")));

  private static final List<FrameToken> HOME_FRAME =
      List.of(
          new PlainText("We have a new "),
          new LinkedText("home", "home"),
          new PlainText(" in this "),
          new LinkedText("town", "town"),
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
            new SupportedSpan("home", "home", HOME_SUPPORT),
            new PlainSpan(" in this "),
            new SupportedSpan("town", "town", TOWN_SUPPORT),
            new PlainSpan("."));
  }

  @Test
  void the_read_word_is_withheld_while_the_others_stay_linked() {
    assertThat(spansOf(HOME_FRAME, (wordId, _) -> wordId.equals("home")))
        .containsExactly(
            new PlainSpan("We have a new "),
            new UnsupportedSpan("home", "home"),
            new PlainSpan(" in this "),
            new SupportedSpan("town", "town", TOWN_SUPPORT),
            new PlainSpan("."));
  }

  @Test
  void a_word_is_withheld_by_what_its_support_says() {
    assertThat(spansOf(HOME_FRAME, (_, support) -> support.text().equals("pueblo")))
        .contains(
            new SupportedSpan("home", "home", HOME_SUPPORT), new UnsupportedSpan("town", "town"));
  }

  @Test
  void a_word_no_lesson_teaches_has_no_support() {
    List<FrameToken> riverFrame = List.of(new PlainText("Our "), new LinkedText("river", "river"));

    assertThat(spansOf(riverFrame, NOTHING_WITHHELD))
        .containsExactly(new PlainSpan("Our "), new UnsupportedSpan("river", "river"));
  }

  @Test
  void a_supported_span_is_of_its_own_word_alone() {
    var town = new SupportedSpan("town", "town", TOWN_SUPPORT);

    assertThat(List.of(town.isOfWord("town"), town.isOfWord("home"))).containsExactly(true, false);
  }

  @Test
  void an_unsupported_span_is_of_its_own_word_alone() {
    var town = new UnsupportedSpan("town", "town");

    assertThat(List.of(town.isOfWord("town"), town.isOfWord("home"))).containsExactly(true, false);
  }

  @Test
  void a_plain_span_is_of_no_word() {
    assertThat(new PlainSpan("town").isOfWord("town")).isFalse();
  }

  private List<FrameSpan> spansOf(List<FrameToken> tokens, Withholding withholding) {
    var townPlacedOut = new WordSupportRule(List.of(), TOWN_LESSON::equals, Scaffold.ES);
    return new FrameSupport(lessons, townPlacedOut).spansOf(tokens, withholding);
  }

  private static LessonWord wordOf(String id, String gloss, String definition) {
    return new LessonWord(
        id, List.of(id), gloss, definition, new WordFrame("It is here.", "It is ____."), List.of());
  }
}
