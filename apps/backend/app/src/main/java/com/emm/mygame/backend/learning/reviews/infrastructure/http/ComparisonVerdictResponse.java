package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.answers.domain.WordComparison;
import java.util.List;

record ComparisonVerdictResponse(
    String kind,
    String word,
    List<ComparedFrameSpanResponse> frame,
    List<ComparedTypedSpanResponse> typed)
    implements ReviewVerdictResponse {

  ComparisonVerdictResponse {
    frame = List.copyOf(frame);
    typed = List.copyOf(typed);
  }

  static ComparisonVerdictResponse of(WordComparison comparison) {
    return new ComparisonVerdictResponse(
        "comparison",
        comparison.word(),
        comparison.sentence().frame().stream().map(ComparedFrameSpanResponse::of).toList(),
        comparison.sentence().typed().stream().map(ComparedTypedSpanResponse::of).toList());
  }
}
