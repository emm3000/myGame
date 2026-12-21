package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;

record LessonOfFiles(String id, List<LexiconEntry> words) {

  LessonOfFiles {
    words = List.copyOf(words);
  }

  boolean teachesOnlyUnits() {
    return words.stream().allMatch(LexiconEntry::isUnit);
  }

  boolean teachesOnlyWorkWords() {
    return words.stream().allMatch(LexiconEntry::isWorkWord);
  }
}
