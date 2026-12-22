package com.emm.mygame.backend.learning.answers.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SentenceReadingTest {

  @Test
  void a_sentence_is_read_in_lower_case_as_its_words_and_its_marks() {
    assertThat(SentenceReading.of("I study English on Monday.").tokens())
        .containsExactly("i", "study", "english", "on", "monday", ".");
  }

  @Test
  void a_mark_with_no_space_around_it_is_a_token_of_its_own() {
    assertThat(SentenceReading.of("Hello,how are you?!").tokens())
        .containsExactly("hello", ",", "how", "are", "you", "?", "!");
  }

  @Test
  void a_word_is_split_at_an_apostrophe() {
    assertThat(SentenceReading.of("I don't know.").tokens())
        .containsExactly("i", "don", "'", "t", "know", ".");
  }

  @Test
  void a_curly_apostrophe_reads_as_a_straight_one() {
    assertThat(SentenceReading.of("I don\u2019t know.").tokens())
        .containsExactly("i", "don", "'", "t", "know", ".");
  }

  @Test
  void curly_double_quotes_read_as_straight_ones() {
    assertThat(SentenceReading.of("She said \u201cno\u201d.").tokens())
        .containsExactly("she", "said", "\"", "no", "\"", ".");
  }

  @Test
  void an_accent_written_apart_from_its_letter_stays_in_its_word() {
    assertThat(SentenceReading.of("I like cafe\u0301.").tokens())
        .containsExactly("i", "like", "cafe\u0301", ".");
  }

  @Test
  void an_emoji_is_one_token() {
    assertThat(SentenceReading.of("Go home \uD83D\uDE00").tokens())
        .containsExactly("go", "home", "\uD83D\uDE00");
  }

  @ParameterizedTest
  @ValueSource(
      ints = {
        0x09, 0x0A, 0x0B, 0x0C, 0x0D, 0x20, 0xA0, 0x1680, 0x2000, 0x200A, 0x2028, 0x2029, 0x202F,
        0x205F, 0x3000, 0xFEFF
      })
  void every_space_of_javascript_separates_words_and_is_no_token(int space) {
    assertThat(SentenceReading.of("like" + Character.toString(space) + "coffee").tokens())
        .containsExactly("like", "coffee");
  }

  @Test
  void an_empty_sentence_has_no_token() {
    assertThat(SentenceReading.of("").tokens()).isEmpty();
  }
}
