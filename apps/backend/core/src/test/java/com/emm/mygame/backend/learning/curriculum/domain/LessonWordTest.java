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

  @Test
  void a_word_means_its_gloss_under_the_spanish_scaffold() {
    assertThat(HOME.meaningUnder(Scaffold.ES)).isEqualTo("hogar");
  }

  @Test
  void a_word_means_its_definition_with_no_scaffold() {
    assertThat(HOME.meaningUnder(Scaffold.NONE)).isEqualTo("the place where you live");
  }
}
