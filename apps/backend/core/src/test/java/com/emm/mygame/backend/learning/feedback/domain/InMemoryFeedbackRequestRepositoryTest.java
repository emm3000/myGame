package com.emm.mygame.backend.learning.feedback.domain;

class InMemoryFeedbackRequestRepositoryTest extends FeedbackRequestRepositoryContractTest {

  private final InMemoryFeedbackRequestRepository requests =
      new InMemoryFeedbackRequestRepository();

  @Override
  protected FeedbackRequestRepository requests() {
    return requests;
  }
}
