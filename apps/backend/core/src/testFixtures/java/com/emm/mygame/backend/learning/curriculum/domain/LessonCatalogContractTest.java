package com.emm.mygame.backend.learning.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public abstract class LessonCatalogContractTest {

  protected abstract LessonCatalog recordedLessons();

  @Test
  void the_lessons_come_in_the_order_of_the_curriculum() {
    assertThat(recordedLessons().lessons())
        .extracting(Lesson::id)
        .containsExactly("lesson-1", "lesson-2", "lesson-3", "lesson-4", "lesson-5");
  }

  @Test
  void a_lesson_is_found_by_its_id() {
    assertThat(recordedLessons().findLesson("lesson-2")).map(Lesson::id).contains("lesson-2");
  }

  @Test
  void an_id_no_lesson_has_finds_none() {
    assertThat(recordedLessons().findLesson("lesson-900")).isEmpty();
  }

  @Test
  void a_lesson_is_found_by_any_word_it_teaches() {
    assertThat(recordedLessons().findLessonOfWord("word-32")).map(Lesson::id).contains("lesson-3");
  }

  @Test
  void a_word_no_lesson_teaches_finds_none() {
    assertThat(recordedLessons().findLessonOfWord("word-4")).isEmpty();
  }

  @Test
  void a_headword_no_lesson_teaches_is_a_headword() {
    assertThat(recordedLessons().isHeadword("school")).isTrue();
  }

  @Test
  void a_headword_is_one_in_any_letter_case() {
    assertThat(recordedLessons().isHeadword("School")).isTrue();
  }

  @Test
  void a_taught_word_off_the_list_is_no_headword() {
    assertThat(recordedLessons().isHeadword("laptop")).isFalse();
  }
}
