package com.emm.mygame.backend.learning.answers.domain;

import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;

public record WordComparison(String word, SentenceComparison sentence) {

  public static WordComparison of(LessonWord word, String frame, String typed) {
    return new WordComparison(word.acceptedForms().getFirst(), SentenceComparison.of(frame, typed));
  }
}
