package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.ReadableWord;
import java.util.List;

record ReadableWordResponse(
    String wordId, String word, WordSupportResponse support, List<KeepGoingSpanResponse> frame) {

  ReadableWordResponse {
    frame = List.copyOf(frame);
  }

  static ReadableWordResponse of(ReadableWord read) {
    return new ReadableWordResponse(
        read.wordId(),
        read.word(),
        WordSupportResponse.of(read.support()),
        read.frame().stream().map(span -> KeepGoingSpanResponse.of(span, read.wordId())).toList());
  }
}
