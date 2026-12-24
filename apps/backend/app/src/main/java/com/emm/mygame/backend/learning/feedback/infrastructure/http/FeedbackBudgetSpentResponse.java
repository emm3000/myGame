package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;
import java.time.Instant;

record FeedbackBudgetSpentResponse(String kind, Params params) {

  record Params(String nextAt) {}

  static FeedbackBudgetSpentResponse from(Instant nextAt) {
    return new FeedbackBudgetSpentResponse(
        "FeedbackBudgetSpent", new Params(WireInstant.toText(nextAt)));
  }
}
