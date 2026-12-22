package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.guidance.domain.CaughtUp;
import com.emm.mygame.backend.learning.guidance.domain.LearnerNextStep;
import com.emm.mygame.backend.learning.guidance.domain.LessonToStudy;
import com.emm.mygame.backend.learning.guidance.domain.ReviewsDue;

sealed interface NextStepResponse
    permits ReviewsStepResponse, LessonToStudyStepResponse, CaughtUpStepResponse {

  static NextStepResponse of(LearnerNextStep step) {
    return switch (step) {
      case ReviewsDue reviews -> ReviewsStepResponse.of(reviews);
      case LessonToStudy study -> LessonToStudyStepResponse.of(study);
      case CaughtUp caughtUp -> CaughtUpStepResponse.of(caughtUp);
    };
  }
}
