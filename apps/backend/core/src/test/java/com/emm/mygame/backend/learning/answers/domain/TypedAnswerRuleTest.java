package com.emm.mygame.backend.learning.answers.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TypedAnswerRuleTest {

  private static final String LETTER_OF_TWO_CHARS = "\uD835\uDC1A";

  @Test
  void the_word_is_right_in_any_capitals() {
    assertThat(gradeOf("SCHOOL", "school")).isEqualTo(TypedAnswerGrade.CORRECT);
  }

  @Test
  void the_word_is_right_in_any_spacing() {
    assertThat(gradeOf("  give   up ", "give up")).isEqualTo(TypedAnswerGrade.CORRECT);
  }

  @Test
  void an_accepted_form_is_normalized_like_the_answer() {
    assertThat(gradeOf("don't go", "Don\u2019t  go")).isEqualTo(TypedAnswerGrade.CORRECT);
  }

  @Test
  void an_accepted_form_that_is_not_the_lemma_is_right() {
    assertThat(gradeOf("works", "work", "works")).isEqualTo(TypedAnswerGrade.CORRECT);
  }

  @Test
  void one_slip_from_an_accepted_form_that_is_not_the_lemma_is_a_near_miss() {
    assertThat(gradeOf("wokred", "work", "worked")).isEqualTo(TypedAnswerGrade.NEAR_MISS);
  }

  @ParameterizedTest
  @ValueSource(strings = {"scool", "schoool", "schoal"})
  void one_letter_dropped_added_or_changed_is_a_near_miss(String answer) {
    assertThat(gradeOf(answer, "school")).isEqualTo(TypedAnswerGrade.NEAR_MISS);
  }

  @ParameterizedTest
  @ValueSource(strings = {"cshool", "shcool", "scholo"})
  void two_neighbours_swapped_are_one_slip(String answer) {
    assertThat(gradeOf(answer, "school")).isEqualTo(TypedAnswerGrade.NEAR_MISS);
  }

  @ParameterizedTest
  @ValueSource(strings = {"scol", "shcol", "", "house"})
  void two_slips_or_more_are_wrong(String answer) {
    assertThat(gradeOf(answer, "school")).isEqualTo(TypedAnswerGrade.WRONG);
  }

  @Test
  void a_slip_that_is_a_headword_is_wrong() {
    assertThat(gradeOf("foot", "food")).isEqualTo(TypedAnswerGrade.WRONG);
  }

  @Test
  void a_form_of_three_letters_has_no_near_miss() {
    assertThat(gradeOf("ca", "cat")).isEqualTo(TypedAnswerGrade.WRONG);
  }

  @Test
  void a_letter_of_two_chars_counts_as_one_toward_the_four() {
    assertThat(gradeOf("ct", "ct" + LETTER_OF_TWO_CHARS)).isEqualTo(TypedAnswerGrade.WRONG);
  }

  @Test
  void a_letter_of_two_chars_dropped_is_one_slip() {
    assertThat(gradeOf("scho", "scho" + LETTER_OF_TWO_CHARS)).isEqualTo(TypedAnswerGrade.NEAR_MISS);
  }

  @ParameterizedTest
  @ValueSource(strings = {"gve up", "igve up"})
  void one_slip_in_one_word_of_a_unit_is_a_near_miss(String answer) {
    assertThat(gradeOf(answer, "give up")).isEqualTo(TypedAnswerGrade.NEAR_MISS);
  }

  @Test
  void a_word_of_a_unit_that_slips_into_a_headword_is_wrong() {
    assertThat(gradeOf("pack up", "pick up")).isEqualTo(TypedAnswerGrade.WRONG);
  }

  @Test
  void a_slip_in_a_word_of_a_unit_under_four_letters_is_wrong() {
    assertThat(gradeOf("give ap", "give up")).isEqualTo(TypedAnswerGrade.WRONG);
  }

  @Test
  void a_slip_in_each_of_two_words_of_a_unit_is_wrong() {
    assertThat(gradeOf("lok forwrd", "look forward")).isEqualTo(TypedAnswerGrade.WRONG);
  }

  @ParameterizedTest
  @ValueSource(strings = {"lookforward to", "look forwardto"})
  void a_space_dropped_from_a_unit_is_a_near_miss(String answer) {
    assertThat(gradeOf(answer, "look forward to")).isEqualTo(TypedAnswerGrade.NEAR_MISS);
  }

  @Test
  void a_space_dropped_from_a_unit_is_a_near_miss_though_it_makes_a_headword() {
    assertThat(gradeOf("maybe", "may be")).isEqualTo(TypedAnswerGrade.NEAR_MISS);
  }

  @ParameterizedTest
  @ValueSource(strings = {"give", "give up it", "g ive up"})
  void a_unit_with_a_word_too_few_or_too_many_is_wrong(String answer) {
    assertThat(gradeOf(answer, "give up")).isEqualTo(TypedAnswerGrade.WRONG);
  }

  private static TypedAnswerGrade gradeOf(String answer, String... acceptedForms) {
    var lessons = new InMemoryLessonCatalog();
    List.of("foot", "food", "school", "house", "pick", "pack", "give", "maybe")
        .forEach(lessons::listHeadword);
    return new TypedAnswerRule(lessons).grade(answer, List.of(acceptedForms));
  }
}
