package com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AdmitSentenceFeedbackCommandTest {

  @Test
  void prints_no_text_of_the_learner() {
    var command =
        new AdmitSentenceFeedbackCommand(
            new PlayerId(new UUID(0, 1)), "home", OwnSentence.of("My private sentence"));

    assertThat(command.toString()).doesNotContainIgnoringCase("my private sentence");
  }
}
