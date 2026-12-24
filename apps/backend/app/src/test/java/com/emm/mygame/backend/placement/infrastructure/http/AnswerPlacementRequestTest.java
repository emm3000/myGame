package com.emm.mygame.backend.placement.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class AnswerPlacementRequestTest {

  @Test
  void prints_no_value_it_was_sent() {
    assertThat(
            new AnswerPlacementRequest(
                3, List.of(new PlacementAnswerRequest("sent-word", "sent-choice"))))
        .asString()
        .doesNotContain("3", "sent-word", "sent-choice");
  }
}
