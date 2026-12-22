package com.emm.mygame.backend.learning.reviews.domain;

import java.time.Instant;

public final class ReviewNotDueException extends ReviewException {

  private final Instant dueAt;

  public ReviewNotDueException(Instant dueAt) {
    this.dueAt = dueAt;
  }

  public Instant dueAt() {
    return dueAt;
  }
}
