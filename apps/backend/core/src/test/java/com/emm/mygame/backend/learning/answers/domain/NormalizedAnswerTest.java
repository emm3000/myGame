package com.emm.mygame.backend.learning.answers.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NormalizedAnswerTest {

  @Test
  void an_accent_typed_as_a_combining_mark_joins_its_letter() {
    assertThat(textOf("cafe\u0301")).isEqualTo("caf\u00E9");
  }

  @Test
  void a_curly_apostrophe_is_made_straight() {
    assertThat(textOf("don\u2019t")).isEqualTo("don't");
  }

  @ParameterizedTest
  @ValueSource(strings = {" ", "\t", "\n", "\u00A0", "\u2003", "\u2028", "\uFEFF"})
  void the_spaces_around_an_answer_are_dropped(String space) {
    assertThat(textOf(space + space + "school" + space)).isEqualTo("school");
  }

  @ParameterizedTest
  @ValueSource(strings = {" ", "\t", "\n", "\u00A0", "\u2003", "\u2028", "\uFEFF"})
  void the_spaces_inside_an_answer_are_made_one(String space) {
    assertThat(textOf("give" + space + space + "up")).isEqualTo("give up");
  }

  @ParameterizedTest
  @ValueSource(strings = {"\u0085", "\u001C"})
  void a_control_character_that_javascript_does_not_trim_is_kept(String control) {
    assertThat(textOf("school " + control)).isEqualTo("school " + control);
  }

  @Test
  void capitals_are_lowered_the_same_way_under_a_turkish_default_locale() {
    Locale machineLocale = Locale.getDefault();
    Locale.setDefault(Locale.of("tr", "TR"));
    try {
      assertThat(textOf("GIVE IN")).isEqualTo("give in");
    } finally {
      Locale.setDefault(machineLocale);
    }
  }

  private static String textOf(String answer) {
    return new NormalizedAnswer(answer).text();
  }
}
