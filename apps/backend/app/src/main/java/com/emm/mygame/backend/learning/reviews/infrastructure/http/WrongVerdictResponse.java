package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.AnsweredReview;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;

record WrongVerdictResponse(
    String kind,
    String word,
    String gloss,
    String dueAt,
    int stableWordCount,
    int retainedWordCount)
    implements ReviewVerdictResponse {

  static WrongVerdictResponse of(AnsweredReview answered) {
    RatedReview rated = answered.rated();
    return new WrongVerdictResponse(
        "wrong",
        answered.word(),
        answered.meaning(),
        WireInstant.toText(rated.dueAt()),
        rated.stableWordCount(),
        rated.retainedWordCount());
  }
}
