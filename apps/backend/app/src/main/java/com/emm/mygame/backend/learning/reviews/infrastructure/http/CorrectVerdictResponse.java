package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.AnsweredReview;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;

record CorrectVerdictResponse(
    String kind,
    String word,
    String gloss,
    String dueAt,
    int stableWordCount,
    int retainedWordCount,
    RetainedLessonResponse retainedLesson)
    implements ReviewVerdictResponse {

  static CorrectVerdictResponse of(AnsweredReview answered) {
    RatedReview rated = answered.rated();
    return new CorrectVerdictResponse(
        "correct",
        answered.word(),
        answered.meaning(),
        WireInstant.toText(rated.dueAt()),
        rated.stableWordCount(),
        rated.retainedWordCount(),
        rated.retainedLesson().map(RetainedLessonResponse::of).orElse(null));
  }
}
