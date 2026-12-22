package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import java.util.List;

public record LearnerLesson(
    Lesson lesson,
    boolean isStudied,
    boolean isRetained,
    List<LearnerWord> words,
    int enteringWordCount) {

  public LearnerLesson {
    words = List.copyOf(words);
  }
}
