package com.emm.mygame.backend.learning.retention.infrastructure.persistence;

import com.emm.mygame.backend.learning.retention.domain.RetainedLesson;
import java.time.temporal.ChronoUnit;

final class RetainedLessonMapper {

  private RetainedLessonMapper() {}

  static RetainedLesson toDomain(RetainedLessonEntity entity) {
    return new RetainedLesson(
        entity.id().lessonId(), entity.retainedAt().truncatedTo(ChronoUnit.MILLIS));
  }
}
