package com.emm.mygame.backend.learning.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OwnSentenceTest {

  private static final String EMOJI = "\uD83D\uDE00";

  @ParameterizedTest
  @ValueSource(strings = {"", " ", "\n\t", "\u00A0", "\uFEFF", " \u2003\u2028\u3000"})
  void a_sentence_of_nothing_but_the_spaces_of_javascript_is_blank(String spaces) {
    assertThat(faultOf(spaces)).isEqualTo(OwnSentenceFault.BLANK);
  }

  @ParameterizedTest
  @ValueSource(strings = {"\u0085", "\u001C"})
  void a_control_character_that_javascript_does_not_trim_is_not_blank(String control) {
    assertThat(faultOf(control)).isEqualTo(OwnSentenceFault.NO_LETTER);
  }

  @Test
  void a_sentence_of_201_characters_is_too_long() {
    assertThat(faultOf(EMOJI + "a".repeat(200))).isEqualTo(OwnSentenceFault.TOO_LONG);
  }

  @Test
  void a_sentence_of_200_characters_is_kept_with_each_emoji_counted_as_one() {
    String longest = EMOJI.repeat(100) + "a".repeat(100);

    assertThat(OwnSentence.of(longest).text()).isEqualTo(longest);
  }

  @ParameterizedTest
  @ValueSource(strings = {"123 ?!", EMOJI, "\u0301"})
  void a_sentence_of_digits_marks_or_emoji_alone_has_no_letter(String letterless) {
    assertThat(faultOf(letterless)).isEqualTo(OwnSentenceFault.NO_LETTER);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "I like \u5BFF\u53F8.",
        "I live in \u041C\u043E\u0441\u043A\u0432\u0430.",
        "\u03B1"
      })
  void a_letter_of_another_script_is_not_latin(String sentence) {
    assertThat(faultOf(sentence)).isEqualTo(OwnSentenceFault.NOT_LATIN);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "I have 2 dogs.",
        "I have \u0662 dogs.",
        "Go home " + EMOJI,
        "Me gusta el caf\u00E9.",
        "I like cafe\u0301."
      })
  void a_digit_an_emoji_or_an_accent_leaves_a_sentence_latin(String sentence) {
    assertThat(OwnSentence.of(sentence).text()).isEqualTo(sentence);
  }

  @Test
  void a_blank_sentence_over_200_characters_is_blank() {
    assertThat(faultOf(" ".repeat(201))).isEqualTo(OwnSentenceFault.BLANK);
  }

  @Test
  void a_sentence_with_no_letter_over_200_characters_is_too_long() {
    assertThat(faultOf("1".repeat(201))).isEqualTo(OwnSentenceFault.TOO_LONG);
  }

  @Test
  void a_sentence_of_another_script_over_200_characters_is_too_long() {
    assertThat(faultOf("\u5BFF".repeat(201))).isEqualTo(OwnSentenceFault.TOO_LONG);
  }

  @Test
  void the_reading_is_the_tokens_of_the_sentence_joined_with_spaces() {
    assertThat(OwnSentence.of("I don\u2019t\u00A0know,  Ana!").reading())
        .isEqualTo("i don ' t know , ana !");
  }

  @Test
  void a_sentence_that_ends_in_no_mark_has_another_reading() {
    assertThat(OwnSentence.of("I know").reading())
        .isNotEqualTo(OwnSentence.of("I know.").reading());
  }

  private static OwnSentenceFault faultOf(String written) {
    OwnSentenceRefusedException refusal =
        catchThrowableOfType(OwnSentenceRefusedException.class, () -> OwnSentence.of(written));
    assertThat(refusal).as("the refusal of the sentence").isNotNull();
    return refusal.fault();
  }
}
