package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.frames.infrastructure.http.TextSpanResponse;
import com.emm.mygame.backend.learning.prompts.domain.PromptedReview;
import com.emm.mygame.backend.learning.prompts.domain.SentencePrompt;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;
import java.util.List;

record SentenceReviewResponse(
    String wordId,
    String lessonId,
    String dueAt,
    String mode,
    String gloss,
    List<TextSpanResponse> gappedFrame,
    SentenceComparisonResponse comparison)
    implements DueReviewResponse {

  SentenceReviewResponse {
    gappedFrame = List.copyOf(gappedFrame);
  }

  static SentenceReviewResponse from(PromptedReview review, SentencePrompt prompt) {
    return new SentenceReviewResponse(
        review.wordId(),
        review.lessonId(),
        WireInstant.toText(review.dueAt()),
        "sentence",
        prompt.meaning(),
        prompt.gappedFrame().stream().map(TextSpanResponse::from).toList(),
        prompt.comparison().map(SentenceComparisonResponse::from).orElse(null));
  }
}
