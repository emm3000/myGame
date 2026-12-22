package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.frames.infrastructure.http.KeepGoingSpanResponse;
import com.emm.mygame.backend.learning.overview.domain.UnreviewedWord;
import java.util.List;

record WordReadingResponse(String word, List<KeepGoingSpanResponse> frame) {

  WordReadingResponse {
    frame = List.copyOf(frame);
  }

  static WordReadingResponse of(UnreviewedWord unreviewed) {
    return new WordReadingResponse(
        unreviewed.word(),
        unreviewed.readingFrame().stream()
            .map(span -> KeepGoingSpanResponse.of(span, unreviewed.wordId()))
            .toList());
  }
}
