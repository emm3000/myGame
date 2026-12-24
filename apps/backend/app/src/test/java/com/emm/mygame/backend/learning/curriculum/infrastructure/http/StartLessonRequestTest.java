package com.emm.mygame.backend.learning.curriculum.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class StartLessonRequestTest {

  @Test
  void prints_no_value_it_was_sent() {
    assertThat(new StartLessonRequest("sent-lesson")).asString().doesNotContain("sent-lesson");
  }
}
