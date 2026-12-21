package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class MemoryTermsTest {

  @Test
  void the_default_terms_are_the_ones_hono_prints() {
    assertThat(MemoryTerms.DEFAULT)
        .isEqualTo(FsrsCases.printed().chain("good at every due instant").terms());
  }

  @Test
  void refuses_a_count_of_parameters_other_than_21() {
    assertThatThrownBy(() -> new MemoryTerms(List.of(0.212), 0.9, List.of(), List.of(), 1))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
