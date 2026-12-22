package com.emm.mygame.backend.learning.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

public abstract class SentenceFeedbackServiceContractTest {

  protected static final OwnSentence SENTENCE = OwnSentence.of("I go home.");

  protected abstract SentenceFeedbackService serviceThatEndsWith(FeedbackEnd end);

  @Test
  void answers_that_a_sentence_is_natural() {
    assertAnswered(new NaturalSentence());
  }

  @Test
  void answers_a_correction() {
    assertAnswered(new CorrectedSentence("I am going home."));
  }

  @Test
  void answers_that_a_sentence_is_unclear() {
    assertAnswered(new UnclearSentence());
  }

  @Test
  void answers_a_failure_by_its_name() {
    var failure = new FeedbackFailure("KeyMissing");

    assertThat(serviceThatEndsWith(failure).ask(SENTENCE)).isEqualTo(failure);
  }

  private void assertAnswered(SentenceFeedback feedback) {
    var answer =
        new FeedbackAnswer(
            feedback, "openai/gpt-oss-120b", "sentence-feedback-1", "gpt-oss-0805", 380, 256, 64);

    assertThat(serviceThatEndsWith(answer).ask(SENTENCE)).isEqualTo(answer);
  }
}
