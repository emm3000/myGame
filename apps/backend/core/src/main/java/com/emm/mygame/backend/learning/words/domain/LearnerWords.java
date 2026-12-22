package com.emm.mygame.backend.learning.words.domain;

import java.util.List;

public record LearnerWords(
    List<LearnerWord> words,
    WordsToWorkOn toWorkOn,
    List<String> learnedLastWordIds,
    KeptCounts keptCounts) {

  public LearnerWords {
    words = List.copyOf(words);
    learnedLastWordIds = List.copyOf(learnedLastWordIds);
  }
}
