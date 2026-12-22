package com.emm.mygame.backend.learning.answers.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SentenceComparisonTest {

  @Test
  void a_word_of_the_frame_the_typed_sentence_lacks_is_missed() {
    assertThat(missedWordsOf("When do you go home?", "When you go home?")).containsExactly("do");
  }

  @Test
  void a_typed_word_the_frame_lacks_is_extra() {
    assertThat(extraWordsOf("When do you go home?", "When do you go to home?"))
        .containsExactly("to");
  }

  @Test
  void a_word_typed_for_another_is_marked_on_both_sides() {
    assertThat(SentenceComparison.of("You go home?", "you go house"))
        .isEqualTo(
            new SentenceComparison(
                List.of(
                    new FrameWordSpan("You", false),
                    new FrameWordSpan(" ", false),
                    new FrameWordSpan("go", false),
                    new FrameWordSpan(" ", false),
                    new FrameWordSpan("home", true),
                    new FrameWordSpan("?", false)),
                List.of(
                    new TypedWordSpan("you", false),
                    new TypedWordSpan(" ", false),
                    new TypedWordSpan("go", false),
                    new TypedWordSpan(" ", false),
                    new TypedWordSpan("house", true))));
  }

  @Test
  void a_tie_keeps_the_later_word_of_the_frame() {
    assertThat(missedWordsOf("Do you go home?", "You do go home?")).containsExactly("Do");
  }

  @Test
  void a_tie_leaves_out_the_later_typed_word() {
    assertThat(extraWordsOf("Do you go home?", "You do go home?")).containsExactly("do");
  }

  @Test
  void a_word_the_frame_repeats_is_missed_where_it_was_typed_once() {
    assertThat(missedWordsOf("It is what it is.", "It is what is.")).containsExactly("it");
  }

  @Test
  void a_word_typed_twice_is_extra_once() {
    assertThat(SentenceComparison.of("Go home.", "go Go home").typed())
        .startsWith(
            new TypedWordSpan("go", true),
            new TypedWordSpan(" ", false),
            new TypedWordSpan("Go", false));
  }

  @Test
  void a_word_is_missed_when_only_some_of_its_tokens_are() {
    assertThat(missedWordsOf("Keep it, I don't need it.", "Keep it, I don need it."))
        .containsExactly("don't");
  }

  @Test
  void the_comma_after_a_missed_word_is_no_part_of_it() {
    assertThat(missedWordsOf("Keep it, I know.", "Keep, I know.")).containsExactly("it");
  }

  @Test
  void a_marked_word_keeps_the_capitals_and_the_curly_apostrophe_it_was_typed_with() {
    assertThat(extraWordsOf("I know.", "I Don\u2019t know.")).containsExactly("Don\u2019t");
  }

  @Test
  void a_no_break_space_separates_two_words() {
    assertThat(extraWordsOf("Go home.", "Go\u00A0to\u00A0home.")).containsExactly("to");
  }

  @Test
  void an_accent_written_apart_from_its_letter_is_marked_with_its_word() {
    assertThat(extraWordsOf("I like tea.", "I like cafe\u0301.")).containsExactly("cafe\u0301");
  }

  @Test
  void every_word_of_the_frame_is_missed_when_nothing_is_typed() {
    assertThat(missedWordsOf("Go home.", "")).containsExactly("Go", "home");
  }

  @Test
  void an_empty_sentence_has_no_span() {
    assertThat(SentenceComparison.of("Go home.", "").typed()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      ignoreLeadingAndTrailingWhitespace = false,
      value = {
        "Keep it, I don't need it.|keep  it\u2026 i don\u2019t \u201cneed\u201d it \n",
        "When do you go home?| \u2014 \u00BFcu\u00E1ndo go cafe\u0301 \uD83D\uDC69\u200D\uD83D\uDE80 home?! ",
        "Go home.|\u00A0go\uFEFFhome\u2028"
      })
  void the_spans_of_each_side_join_back_to_its_text(String frame, String typed) {
    SentenceComparison comparison = SentenceComparison.of(frame, typed);

    assertThat(List.of(frameTextOf(comparison), typedTextOf(comparison)))
        .containsExactly(frame, typed);
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "When do you go home?|when do you go home",
        "Keep it, I don't need it.|keep it i don\u2019t need it",
        "Go home.|go\u00A0home"
      })
  void other_capitals_marks_quotes_or_spaces_leave_the_same_sentence(String frame, String typed) {
    assertThat(SentenceComparison.of(frame, typed).isSameSentence()).isTrue();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "When do you go home?|When you go home?",
        "Go home.|Go to home.",
        "Keep it, I don't need it.|Keep it, I dont need it."
      })
  void a_missed_or_an_extra_word_makes_another_sentence(String frame, String typed) {
    assertThat(SentenceComparison.of(frame, typed).isSameSentence()).isFalse();
  }

  private static List<String> missedWordsOf(String frame, String typed) {
    return SentenceComparison.of(frame, typed).frame().stream()
        .filter(FrameWordSpan::isMissed)
        .map(FrameWordSpan::text)
        .toList();
  }

  private static List<String> extraWordsOf(String frame, String typed) {
    return SentenceComparison.of(frame, typed).typed().stream()
        .filter(TypedWordSpan::isExtra)
        .map(TypedWordSpan::text)
        .toList();
  }

  private static String frameTextOf(SentenceComparison comparison) {
    return comparison.frame().stream().map(FrameWordSpan::text).collect(Collectors.joining());
  }

  private static String typedTextOf(SentenceComparison comparison) {
    return comparison.typed().stream().map(TypedWordSpan::text).collect(Collectors.joining());
  }
}
