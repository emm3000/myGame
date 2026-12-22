package com.emm.mygame.backend.learning.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FeedbackRequestTest {

  @Test
  void says_no_text_of_the_learner_when_a_request_is_printed() {
    var request =
        new FeedbackRequest(
            new UUID(1, 1),
            new PlayerId(new UUID(0, 1)),
            "home",
            OwnSentence.of("My private sentence"),
            Instant.parse("2026-12-04T12:00:00Z"));

    assertThat(request.toString()).doesNotContainIgnoringCase("my private sentence");
  }

  @Test
  void says_no_correction_when_an_answer_is_printed() {
    var answer =
        new FeedbackAnswer(new CorrectedSentence("My private correction"), "m", "p", "s", 1, 0, 1);

    assertThat(answer.toString()).doesNotContain("My private correction");
  }

  @Test
  void refuses_a_corrected_sentence_with_no_correction() {
    assertThatThrownBy(() -> new CorrectedSentence(null))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
