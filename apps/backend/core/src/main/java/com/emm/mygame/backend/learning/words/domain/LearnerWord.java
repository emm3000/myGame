package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import java.util.List;

public record LearnerWord(
    String wordId,
    WordStanding standing,
    String word,
    String meaning,
    List<SentenceSpan> sentence) {

  public LearnerWord {
    sentence = List.copyOf(sentence);
  }
}
