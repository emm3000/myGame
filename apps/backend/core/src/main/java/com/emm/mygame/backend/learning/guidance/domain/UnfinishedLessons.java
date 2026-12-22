package com.emm.mygame.backend.learning.guidance.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public record UnfinishedLessons(List<String> lessonIds) {

  public UnfinishedLessons {
    lessonIds = List.copyOf(lessonIds);
  }

  public static UnfinishedLessons of(
      List<Lesson> curriculum,
      Set<String> heldWordIds,
      PlacedOutBands placedOutBands,
      BandCatalog catalog) {
    return new UnfinishedLessons(
        curriculum.stream()
            .filter(lesson -> !placedOutBands.cover(lesson, catalog))
            .filter(lesson -> hasWordWithNoCard(lesson, heldWordIds))
            .map(Lesson::id)
            .toList());
  }

  public Optional<String> firstId() {
    return lessonIds.stream().findFirst();
  }

  private static boolean hasWordWithNoCard(Lesson lesson, Set<String> heldWordIds) {
    return lesson.words().stream().map(LessonWord::id).anyMatch(id -> !heldWordIds.contains(id));
  }
}
