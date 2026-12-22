package com.emm.mygame.backend.learning.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class BandTest {

  @ParameterizedTest
  @CsvSource({"1, ONE", "2, TWO", "3, THREE"})
  void answers_the_band_of_each_number(int number, Band band) {
    assertThat(Band.of(number)).isEqualTo(band);
  }

  @ParameterizedTest
  @CsvSource({"ONE, 1", "TWO, 2", "THREE, 3"})
  void has_the_number_that_answers_it(Band band, int number) {
    assertThat(band.number()).isEqualTo(number);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 4})
  void refuses_the_number_of_no_band(int number) {
    assertThatThrownBy(() -> Band.of(number))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Band " + number + " is unknown");
  }
}
