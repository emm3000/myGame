package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.AnsweredReview;

sealed interface ReviewVerdictResponse permits CorrectVerdictResponse, WrongVerdictResponse {

  static ReviewVerdictResponse of(AnsweredReview answered) {
    return answered.rated().rating() == MemoryRating.AGAIN
        ? WrongVerdictResponse.of(answered)
        : CorrectVerdictResponse.of(answered);
  }
}
