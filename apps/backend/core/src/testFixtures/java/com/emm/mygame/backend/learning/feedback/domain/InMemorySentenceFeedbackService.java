package com.emm.mygame.backend.learning.feedback.domain;

public class InMemorySentenceFeedbackService implements SentenceFeedbackService {

  private final FeedbackEnd end;

  public InMemorySentenceFeedbackService(FeedbackEnd end) {
    this.end = end;
  }

  @Override
  public FeedbackEnd ask(OwnSentence sentence) {
    return end;
  }
}
