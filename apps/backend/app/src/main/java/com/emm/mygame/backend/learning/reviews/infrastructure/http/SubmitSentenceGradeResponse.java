package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.application.submitsentencegrade.GradedSentence;

record SubmitSentenceGradeResponse(ReviewVerdictResponse verdict) {

  static SubmitSentenceGradeResponse of(GradedSentence graded) {
    return new SubmitSentenceGradeResponse(ReviewVerdictResponse.of(graded));
  }

  @Override
  public String toString() {
    return "SubmitSentenceGradeResponse[verdict=redacted]";
  }
}
