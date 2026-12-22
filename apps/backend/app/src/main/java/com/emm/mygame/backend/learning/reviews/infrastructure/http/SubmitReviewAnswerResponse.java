package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.AnsweredReview;

record SubmitReviewAnswerResponse(ReviewVerdictResponse verdict) {

  static SubmitReviewAnswerResponse of(AnsweredReview answered) {
    return new SubmitReviewAnswerResponse(ReviewVerdictResponse.of(answered));
  }

  @Override
  public String toString() {
    return "SubmitReviewAnswerResponse[verdict=redacted]";
  }
}
