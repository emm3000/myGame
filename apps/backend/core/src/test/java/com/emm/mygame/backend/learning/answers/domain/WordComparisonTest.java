package com.emm.mygame.backend.learning.answers.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import java.util.List;
import org.junit.jupiter.api.Test;

class WordComparisonTest {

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
  void a_comparison_names_the_first_accepted_form_of_its_word() {
    assertThat(WordComparison.of(GO, "Go home.", "go house"))
        .isEqualTo(new WordComparison("go", SentenceComparison.of("Go home.", "go house")));
  }

  @Test
  void the_anchor_frame_is_found_by_the_gap_it_was_shown_with() {
    assertThat(WordComparison.comparedFrameOf(GO, "____ home.")).contains("Go home.");
  }

  @Test
  void a_later_frame_is_found_by_the_gap_it_was_shown_with() {
    assertThat(WordComparison.comparedFrameOf(GO, "When do you ____?")).contains("When do you go?");
  }

  @Test
  void a_frame_the_word_no_longer_has_is_not_found() {
    assertThat(WordComparison.comparedFrameOf(GO, "We ____ to work.")).isEmpty();
  }
}
