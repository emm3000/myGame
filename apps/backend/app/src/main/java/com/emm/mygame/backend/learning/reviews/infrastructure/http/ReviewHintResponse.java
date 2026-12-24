package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.application.requestreviewhint.ReviewHint;
import java.util.List;

record ReviewHintResponse(List<WordHintResponse> words) {

  ReviewHintResponse {
    words = List.copyOf(words);
  }

  static ReviewHintResponse of(ReviewHint hint) {
    return new ReviewHintResponse(hint.words().stream().map(WordHintResponse::of).toList());
  }

  @Override
  public String toString() {
    return "ReviewHintResponse[words=redacted]";
  }
}
