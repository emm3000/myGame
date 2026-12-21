package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NewPasswordTest {

  private static final String FOUR_EMOJI = "🌾🌾🌾🌾";

  @ParameterizedTest
  @ValueSource(strings = {"", "corta77", FOUR_EMOJI})
  void refuses_fewer_than_eight_code_points(String written) {
    assertThatThrownBy(() -> NewPassword.of(written)).isInstanceOf(WeakPasswordException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"ocho-ya!", "        ", FOUR_EMOJI + FOUR_EMOJI})
  void keeps_eight_code_points_as_they_were_written(String written) {
    assertThat(NewPassword.of(written).value()).isEqualTo(written);
  }

  @Test
  void never_prints_its_value() {
    assertThat(NewPassword.of("acero-y-trigo")).asString().doesNotContain("acero-y-trigo");
  }
}
