package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.RatedAnswer;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;

record CloseVerdictResponse(
    String kind,
    String word,
    String gloss,
    String dueAt,
    int stableWordCount,
    int retainedWordCount)
    implements ReviewVerdictResponse {

  static CloseVerdictResponse of(RatedAnswer answered) {
    RatedReview rated = answered.rated();
    return new CloseVerdictResponse(
        "close",
        answered.word(),
        answered.meaning(),
        WireInstant.toText(rated.dueAt()),
        rated.stableWordCount(),
        rated.retainedWordCount());
  }
}
