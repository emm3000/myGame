package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SubmitReviewAnswerRequestTest {

  @Test
  void never_prints_its_answer() {
    assertThat(new SubmitReviewAnswerRequest("my private answer"))
        .asString()
        .doesNotContain("my private answer");
  }
}
