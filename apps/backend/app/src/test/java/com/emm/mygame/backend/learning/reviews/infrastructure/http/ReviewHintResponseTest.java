package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ReviewHintResponseTest {

  @Test
  void never_prints_a_first_letter() {
    assertThat(new ReviewHintResponse(List.of(new WordHintResponse("Q", 6))))
        .asString()
        .doesNotContain("Q");
  }
}
