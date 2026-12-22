package com.emm.mygame.backend.learning.feedback.domain;

public final class OwnSentenceRefusedException extends FeedbackException {

  private final OwnSentenceFault fault;

  public OwnSentenceRefusedException(OwnSentenceFault fault) {
    this.fault = fault;
  }

  public OwnSentenceFault fault() {
    return fault;
  }
}
