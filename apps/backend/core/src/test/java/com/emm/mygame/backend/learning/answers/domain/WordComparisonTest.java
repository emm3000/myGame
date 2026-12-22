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
}
