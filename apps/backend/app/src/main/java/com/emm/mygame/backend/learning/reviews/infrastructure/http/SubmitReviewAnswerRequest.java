package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.CodePointLength;

record SubmitReviewAnswerRequest(@NotNull @CodePointLength(max = 100) String answer) {

  @Override
  public String toString() {
    return "SubmitReviewAnswerRequest[answer=redacted]";
  }
}
