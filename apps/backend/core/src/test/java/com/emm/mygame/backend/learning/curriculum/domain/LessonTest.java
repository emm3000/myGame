package com.emm.mygame.backend.learning.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class LessonTest {

  @Test
  void a_lesson_with_one_card_is_studied() {
    Lesson lesson = DraftedLesson.of("lesson-1", "home", "glass");

    assertThat(lesson.isStudiedWith(Set.of("lesson-1-glass"))).isTrue();
  }

  @Test
  void a_lesson_with_no_card_of_its_words_is_not_studied() {
    Lesson lesson = DraftedLesson.of("lesson-1", "home", "glass");

    assertThat(lesson.isStudiedWith(Set.of("lesson-2-glass"))).isFalse();
  }

  @Test
  void a_lesson_whose_every_lemma_has_two_words_is_a_unit_lesson() {
    assertThat(DraftedLesson.of("lesson-1", "clean up", "find out").isUnitLesson()).isTrue();
  }

  @Test
  void a_lesson_of_a_unit_beside_a_single_word_is_no_unit_lesson() {
    assertThat(DraftedLesson.of("lesson-1", "clean up", "glass").isUnitLesson()).isFalse();
  }
}
