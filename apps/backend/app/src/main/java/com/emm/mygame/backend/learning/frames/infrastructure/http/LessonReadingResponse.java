package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.LessonReading;
import java.util.List;

record LessonReadingResponse(String lessonId, List<ReadableWordResponse> words, int keptCount) {

  LessonReadingResponse {
    words = List.copyOf(words);
  }

  static LessonReadingResponse of(LessonReading reading) {
    return new LessonReadingResponse(
        reading.lessonId(),
        reading.words().stream().map(ReadableWordResponse::of).toList(),
        reading.keptCount());
  }

  @Override
  public String toString() {
    return "LessonReadingResponse[lessonId=redacted, words=redacted, keptCount=%d]"
        .formatted(keptCount);
  }
}
