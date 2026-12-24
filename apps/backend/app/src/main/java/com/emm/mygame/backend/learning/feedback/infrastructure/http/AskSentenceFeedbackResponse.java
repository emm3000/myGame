package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import com.emm.mygame.backend.learning.feedback.domain.CorrectedSentence;
import com.emm.mygame.backend.learning.feedback.domain.NaturalSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;
import com.emm.mygame.backend.learning.feedback.domain.UnclearSentence;
import com.fasterxml.jackson.annotation.JsonInclude;

record AskSentenceFeedbackResponse(
    String kind, @JsonInclude(JsonInclude.Include.NON_NULL) String correction) {

  static AskSentenceFeedbackResponse from(SentenceFeedback feedback) {
    return switch (feedback) {
      case NaturalSentence _ -> new AskSentenceFeedbackResponse("natural", null);
      case CorrectedSentence corrected ->
          new AskSentenceFeedbackResponse("corrected", corrected.correction());
      case UnclearSentence _ -> new AskSentenceFeedbackResponse("unclear", null);
    };
  }

  @Override
  public String toString() {
    return "AskSentenceFeedbackResponse[kind=" + kind + ", correction=redacted]";
  }
}
