package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;

record LessonOfFiles(String id, List<LexiconEntry> words) {

  LessonOfFiles {
    words = List.copyOf(words);
  }
}
