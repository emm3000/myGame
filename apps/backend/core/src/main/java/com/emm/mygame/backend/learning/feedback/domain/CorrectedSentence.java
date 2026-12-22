package com.emm.mygame.backend.learning.feedback.domain;

public record CorrectedSentence(String correction) implements SentenceFeedback {

  public CorrectedSentence {
    if (correction == null) {
      throw new IllegalArgumentException("a corrected sentence has its correction");
    }
  }

  @Override
  public String toString() {
    return "CorrectedSentence[correction=redacted]";
  }
}
