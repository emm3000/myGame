package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;

public record LessonOfFiles(String id, String theme, List<LexiconEntry> words) {

  public LessonOfFiles {
    words = List.copyOf(words);
    for (LexiconEntry word : words) {
      if (word.gloss().es() == null) {
        throw new IllegalArgumentException(
            "word %s of lesson %s has no Spanish gloss".formatted(word.id(), id));
      }
      if (word.definition() == null) {
        throw new IllegalArgumentException(
            "word %s of lesson %s has no definition".formatted(word.id(), id));
      }
    }
  }

  boolean teachesOnlyUnits() {
    return words.stream().allMatch(LexiconEntry::isUnit);
  }

  boolean teachesOnlyWorkWords() {
    return words.stream().allMatch(LexiconEntry::isWorkWord);
  }
}
