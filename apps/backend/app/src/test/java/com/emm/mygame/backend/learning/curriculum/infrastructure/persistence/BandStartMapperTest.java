package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BandStartMapperTest {

  @Test
  void refuses_a_stored_band_past_the_third() {
    assertThatThrownBy(() -> BandStartMapper.bandOf(4)).isInstanceOf(IllegalStateException.class);
  }
}
