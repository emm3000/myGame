package com.emm.mygame.backend.learning.feedback.domain;

import java.time.Instant;

public final class FeedbackBudgetSpentException extends FeedbackException {

  private final Instant nextAt;

  public FeedbackBudgetSpentException(Instant nextAt) {
    this.nextAt = nextAt;
  }

  public Instant nextAt() {
    return nextAt;
  }
}
