package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

record AskSentenceFeedbackRequest(@NotEmpty String wordId, @NotNull String sentence) {

  @Override
  public String toString() {
    return "AskSentenceFeedbackRequest[wordId=redacted, sentence=redacted]";
  }
}
