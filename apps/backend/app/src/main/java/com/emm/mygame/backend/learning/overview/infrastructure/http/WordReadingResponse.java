package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.frames.infrastructure.http.FrameSpanResponse;
import com.emm.mygame.backend.learning.overview.domain.UnreviewedWord;
import java.util.List;

record WordReadingResponse(String word, List<FrameSpanResponse> frame) {

  WordReadingResponse {
    frame = List.copyOf(frame);
  }

  static WordReadingResponse of(UnreviewedWord unreviewed) {
    return new WordReadingResponse(
        unreviewed.word(),
        unreviewed.readingFrame().stream()
            .map(span -> FrameSpanResponse.of(span, unreviewed.wordId()))
            .toList());
  }
}
