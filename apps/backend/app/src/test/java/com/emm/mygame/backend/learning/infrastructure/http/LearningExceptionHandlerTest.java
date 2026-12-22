package com.emm.mygame.backend.learning.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.OrderUtils;

class LearningExceptionHandlerTest {

  @Test
  void comes_before_the_advice_that_answers_every_exception_with_500() {
    assertThat(OrderUtils.getOrder(LearningExceptionHandler.class))
        .isEqualTo(Ordered.HIGHEST_PRECEDENCE);
  }
}
