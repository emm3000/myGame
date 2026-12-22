package com.emm.mygame.backend.learning.feedback.domain;

class InMemorySentenceFeedbackServiceTest extends SentenceFeedbackServiceContractTest {

  @Override
  protected SentenceFeedbackService serviceThatEndsWith(FeedbackEnd end) {
    return new InMemorySentenceFeedbackService(end);
  }
}
