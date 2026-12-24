package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.frames.infrastructure.http.TextSpanResponse;
import com.emm.mygame.backend.learning.prompts.domain.PromptedReview;
import com.emm.mygame.backend.learning.prompts.domain.RecallPrompt;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;
import java.util.List;

record RecallReviewResponse(
    String wordId,
    String lessonId,
    String dueAt,
    String mode,
    String gloss,
    List<TextSpanResponse> gappedFrame)
    implements DueReviewResponse {

  RecallReviewResponse {
    gappedFrame = List.copyOf(gappedFrame);
  }

  static RecallReviewResponse from(PromptedReview review, RecallPrompt prompt) {
    return new RecallReviewResponse(
        review.wordId(),
        review.lessonId(),
        WireInstant.toText(review.dueAt()),
        "recall",
        prompt.meaning(),
        prompt.gappedFrame().stream().map(TextSpanResponse::from).toList());
  }
}
