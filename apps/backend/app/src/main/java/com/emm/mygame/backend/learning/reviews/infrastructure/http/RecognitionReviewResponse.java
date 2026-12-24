package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.frames.infrastructure.http.TextSpanResponse;
import com.emm.mygame.backend.learning.prompts.domain.PromptedReview;
import com.emm.mygame.backend.learning.prompts.domain.RecognitionPrompt;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;
import java.util.List;

record RecognitionReviewResponse(
    String wordId,
    String lessonId,
    String dueAt,
    String mode,
    String word,
    List<TextSpanResponse> frame,
    List<OfferedMeaningResponse> choices)
    implements DueReviewResponse {

  RecognitionReviewResponse {
    frame = List.copyOf(frame);
    choices = List.copyOf(choices);
  }

  static RecognitionReviewResponse from(PromptedReview review, RecognitionPrompt prompt) {
    return new RecognitionReviewResponse(
        review.wordId(),
        review.lessonId(),
        WireInstant.toText(review.dueAt()),
        "recognition",
        prompt.word(),
        prompt.frame().stream().map(TextSpanResponse::from).toList(),
        prompt.choices().stream().map(OfferedMeaningResponse::from).toList());
  }
}
