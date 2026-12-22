package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.KeepGoingWord;
import java.util.List;

record KeepGoingFramesResponse(List<KeepGoingWordResponse> words) {

  KeepGoingFramesResponse {
    words = List.copyOf(words);
  }

  static KeepGoingFramesResponse from(List<KeepGoingWord> words) {
    return new KeepGoingFramesResponse(words.stream().map(KeepGoingWordResponse::from).toList());
  }

  @Override
  public String toString() {
    return "KeepGoingFramesResponse[words=redacted]";
  }
}
