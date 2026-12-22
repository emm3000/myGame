package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.answers.domain.WordComparison;
import java.util.List;

record SentenceComparisonResponse(
    String word, List<ComparedFrameSpanResponse> frame, List<ComparedTypedSpanResponse> typed) {

  SentenceComparisonResponse {
    frame = List.copyOf(frame);
    typed = List.copyOf(typed);
  }

  static SentenceComparisonResponse from(WordComparison comparison) {
    return new SentenceComparisonResponse(
        comparison.word(),
        comparison.sentence().frame().stream().map(ComparedFrameSpanResponse::of).toList(),
        comparison.sentence().typed().stream().map(ComparedTypedSpanResponse::of).toList());
  }
}
