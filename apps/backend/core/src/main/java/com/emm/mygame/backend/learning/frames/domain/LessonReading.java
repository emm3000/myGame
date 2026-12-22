package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;

public record LessonReading(String lessonId, List<ReadableWord> words, int keptCount) {

  public LessonReading {
    words = List.copyOf(words);
  }
}
