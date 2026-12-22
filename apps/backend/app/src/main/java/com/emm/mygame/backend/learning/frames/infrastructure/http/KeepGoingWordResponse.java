package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.KeepGoingWord;
import java.util.List;

record KeepGoingWordResponse(String wordId, List<List<FrameSpanResponse>> frames) {

  KeepGoingWordResponse {
    frames = frames.stream().map(List::copyOf).toList();
  }

  static KeepGoingWordResponse from(KeepGoingWord word) {
    return new KeepGoingWordResponse(
        word.wordId(),
        word.frames().stream().map(frame -> describeSpans(frame, word.wordId())).toList());
  }

  private static List<FrameSpanResponse> describeSpans(List<FrameSpan> frame, String readWordId) {
    return frame.stream().map(span -> FrameSpanResponse.of(span, readWordId)).toList();
  }
}
