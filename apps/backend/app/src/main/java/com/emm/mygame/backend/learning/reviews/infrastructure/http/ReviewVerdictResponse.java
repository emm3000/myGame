package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.AnsweredReview;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.ComparedAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.NearMissAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.RatedAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.SameSentenceAnswer;

sealed interface ReviewVerdictResponse
    permits ComparisonVerdictResponse,
        CorrectVerdictResponse,
        NearMissVerdictResponse,
        WrongVerdictResponse {

  static ReviewVerdictResponse of(AnsweredReview answered) {
    return switch (answered) {
      case ComparedAnswer compared -> ComparisonVerdictResponse.of(compared.comparison());
      case SameSentenceAnswer same -> CorrectVerdictResponse.of(same);
      case NearMissAnswer _ -> new NearMissVerdictResponse();
      case RatedAnswer rated when rated.rated().rating() == MemoryRating.AGAIN ->
          WrongVerdictResponse.of(rated);
      case RatedAnswer rated -> CorrectVerdictResponse.of(rated);
    };
  }
}
