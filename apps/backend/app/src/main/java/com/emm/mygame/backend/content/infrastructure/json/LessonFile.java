package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;

record LessonFile(String id, String theme, List<String> wordIds) {

  LessonFile {
    if (theme == null || theme.isEmpty()) {
      throw new IllegalArgumentException("a lesson needs a theme");
    }
    wordIds = List.copyOf(wordIds);
    if (wordIds.isEmpty()) {
      throw new IllegalArgumentException("a lesson names no word");
    }
  }
}
