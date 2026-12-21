package com.emm.mygame.backend.learning.scaffold.domain;

import java.util.Set;

public record ChromeProgress(Set<String> heldWordIds, Set<String> retainedLessonIds) {

  public ChromeProgress {
    heldWordIds = Set.copyOf(heldWordIds);
    retainedLessonIds = Set.copyOf(retainedLessonIds);
  }

  boolean hasStudied(ChromeLesson lesson) {
    return lesson.wordIds().stream().anyMatch(heldWordIds::contains);
  }

  boolean hasRetained(ChromeLesson lesson) {
    return retainedLessonIds.contains(lesson.id());
  }
}
