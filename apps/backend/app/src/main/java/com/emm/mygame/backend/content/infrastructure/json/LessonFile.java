package com.emm.mygame.backend.content.infrastructure.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties("theme")
record LessonFile(String id, List<String> wordIds) {

  LessonFile {
    wordIds = List.copyOf(wordIds);
    if (wordIds.isEmpty()) {
      throw new IllegalArgumentException("a lesson names no word");
    }
  }
}
