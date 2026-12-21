package com.emm.mygame.backend.content.infrastructure.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties({"keepGoing", "keptSecondsBeforeDue", "wordsToWorkOn", "feedbackBudget"})
record CurriculumFile(int chromeLessonCount, List<String> lessonIds) {

  CurriculumFile {
    if (chromeLessonCount < 0) {
      throw new IllegalArgumentException("chromeLessonCount is " + chromeLessonCount);
    }
    lessonIds = List.copyOf(lessonIds);
  }
}
