package com.emm.mygame.backend.learning.retention.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InMemoryRetainedLessonRepository implements RetainedLessonRepository {

  private static final Comparator<RetainedLesson> BY_INSTANT_THEN_LESSON_ID =
      Comparator.comparing(RetainedLesson::retainedAt).thenComparing(RetainedLesson::lessonId);

  private final Map<PlayerId, Map<String, RetainedLesson>> retainedLessons = new HashMap<>();

  @Override
  public List<RetainedLesson> findRetainedLessons(PlayerId playerId) {
    return retainedLessons.getOrDefault(playerId, Map.of()).values().stream()
        .sorted(BY_INSTANT_THEN_LESSON_ID)
        .toList();
  }

  @Override
  public void addIfAbsent(PlayerId playerId, RetainedLesson lesson) {
    var stored =
        new RetainedLesson(lesson.lessonId(), lesson.retainedAt().truncatedTo(ChronoUnit.MILLIS));
    retainedLessons
        .computeIfAbsent(playerId, _ -> new HashMap<>())
        .putIfAbsent(stored.lessonId(), stored);
  }
}
