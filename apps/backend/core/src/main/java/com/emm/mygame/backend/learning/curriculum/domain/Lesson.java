package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;

public record Lesson(String id, String theme, LessonTopic topic, List<LessonWord> words) {

  public Lesson {
    words = List.copyOf(words);
  }
}
