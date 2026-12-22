package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.TextReading;
import java.util.List;

record TextReadingResponse(String id, String title, List<List<TextSpanResponse>> sentences) {

  TextReadingResponse {
    sentences = sentences.stream().map(List::copyOf).toList();
  }

  static TextReadingResponse from(TextReading reading) {
    return new TextReadingResponse(
        reading.id(),
        reading.title(),
        reading.sentences().stream().map(TextReadingResponse::presentSentence).toList());
  }

  private static List<TextSpanResponse> presentSentence(List<FrameSpan> sentence) {
    return sentence.stream().map(TextSpanResponse::from).toList();
  }

  @Override
  public String toString() {
    return "TextReadingResponse[id=%s, title=redacted, sentences=redacted]".formatted(id);
  }
}
