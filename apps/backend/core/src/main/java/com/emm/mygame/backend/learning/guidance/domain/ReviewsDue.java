package com.emm.mygame.backend.learning.guidance.domain;

import com.emm.mygame.backend.learning.reviews.domain.DueCards;
import java.util.List;
import java.util.Optional;

public record ReviewsDue(
    DueCards dueCards, List<String> readFirstLessonIds, UnfinishedLessons unfinishedLessons)
    implements LearnerNextStep {

  public ReviewsDue {
    readFirstLessonIds = List.copyOf(readFirstLessonIds);
  }

  public Optional<String> lessonIdToStudy() {
    return unfinishedLessons.firstId();
  }
}
