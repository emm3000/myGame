package com.emm.mygame.backend.learning.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;
import org.junit.jupiter.api.Test;

class LessonWordTest {

  private static final LessonWord HOME =
      new LessonWord(
          "lesson-1-1",
          List.of("home"),
          "hogar",
          "the place where you live",
          new WordFrame("This is my home.", "This is my ____."),
          List.of());

  private static final LessonWord GO =
      new LessonWord(
          "lesson-1-go",
          List.of("go", "goes"),
          "ir",
          "to move to a place",
          new WordFrame("Go home.", "____ home."),
          List.of(
              new LaterFrame("lesson-4", new WordFrame("When do you go?", "When do you ____?"))));

  @Test
  void a_headword_is_its_lemma_in_lower_case() {
    assertThat(LessonWord.toHeadword("Monday")).isEqualTo("monday");
  }

  @Test
  void a_word_means_its_gloss_under_the_spanish_scaffold() {
    assertThat(HOME.meaningUnder(Scaffold.ES)).isEqualTo("hogar");
  }

  @Test
  void a_word_means_its_definition_with_no_scaffold() {
    assertThat(HOME.meaningUnder(Scaffold.NONE)).isEqualTo("the place where you live");
  }

  @Test
  void the_anchor_frame_is_found_by_the_gap_it_was_shown_with() {
    assertThat(GO.findWholeFrame("____ home.")).contains("Go home.");
  }

  @Test
  void a_later_frame_is_found_by_the_gap_it_was_shown_with() {
    assertThat(GO.findWholeFrame("When do you ____?")).contains("When do you go?");
  }

  @Test
  void a_frame_the_word_no_longer_has_is_not_found() {
    assertThat(GO.findWholeFrame("We ____ to work.")).isEmpty();
  }
}
