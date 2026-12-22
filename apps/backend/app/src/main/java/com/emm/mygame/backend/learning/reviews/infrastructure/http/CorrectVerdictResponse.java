package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.RatedAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.SameSentenceAnswer;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;
import com.fasterxml.jackson.annotation.JsonInclude;

record CorrectVerdictResponse(
    String kind,
    String word,
    String gloss,
    String dueAt,
    int stableWordCount,
    int retainedWordCount,
    RetainedLessonResponse retainedLesson,
    @JsonInclude(JsonInclude.Include.NON_NULL) String frame)
    implements ReviewVerdictResponse {

  static CorrectVerdictResponse of(RatedAnswer answered) {
    return withFrame(answered, null);
  }

  static CorrectVerdictResponse of(SameSentenceAnswer same) {
    return withFrame(same.answer(), same.frame());
  }

  private static CorrectVerdictResponse withFrame(RatedAnswer answered, String frame) {
    RatedReview rated = answered.rated();
    return new CorrectVerdictResponse(
        "correct",
        answered.word(),
        answered.meaning(),
        WireInstant.toText(rated.dueAt()),
        rated.stableWordCount(),
        rated.retainedWordCount(),
        rated.retainedLesson().map(RetainedLessonResponse::of).orElse(null),
        frame);
  }
}
