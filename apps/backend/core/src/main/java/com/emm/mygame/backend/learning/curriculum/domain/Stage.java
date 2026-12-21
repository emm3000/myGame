package com.emm.mygame.backend.learning.curriculum.domain;

import java.util.List;
import java.util.Set;

public record Stage(List<String> lessonIds) {

  public Stage {
    lessonIds = List.copyOf(lessonIds);
  }

  public static Stage of(
      List<Lesson> curriculum,
      Set<String> heldWordIds,
      PlacedOutBands placedOutBands,
      BandCatalog catalog) {
    return new Stage(
        curriculum.stream()
            .filter(lesson -> !lesson.isUnitLesson())
            .takeWhile(lesson ->
                lesson.isStudiedWith(heldWordIds) || placedOutBands.cover(lesson, catalog))
            .map(Lesson::id)
            .toList());
  }
}
