package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;
import java.util.Set;

public record Lesson(String id, String theme, LessonTopic topic, List<LessonWord> words) {

  public Lesson {
    words = List.copyOf(words);
  }

  public boolean isUnitLesson() {
    return words.stream().allMatch(LessonWord::isUnit);
  }

  public boolean isStudiedWith(Set<String> heldWordIds) {
    return words.stream().map(LessonWord::id).anyMatch(heldWordIds::contains);
  }

  public List<LessonWord> findWordsWithoutCard(Set<String> heldWordIds) {
    return words.stream().filter(word -> !heldWordIds.contains(word.id())).toList();
  }
}
