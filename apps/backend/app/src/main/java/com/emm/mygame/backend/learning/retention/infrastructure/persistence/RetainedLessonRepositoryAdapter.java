package com.emm.mygame.backend.learning.retention.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.retention.domain.RetainedLesson;
import com.emm.mygame.backend.learning.retention.domain.RetainedLessonRepository;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class RetainedLessonRepositoryAdapter implements RetainedLessonRepository {

  private final RetainedLessonJpaRepository retainedLessons;

  RetainedLessonRepositoryAdapter(RetainedLessonJpaRepository retainedLessons) {
    this.retainedLessons = retainedLessons;
  }

  @Override
  public List<RetainedLesson> findRetainedLessons(PlayerId playerId) {
    return retainedLessons.findRetainedLessons(playerId.value()).stream()
        .map(RetainedLessonMapper::toDomain)
        .toList();
  }

  @Override
  @Transactional
  public void addIfAbsent(PlayerId playerId, RetainedLesson lesson) {
    retainedLessons.addIfAbsent(
        playerId.value(), lesson.lessonId(), lesson.retainedAt().truncatedTo(ChronoUnit.MILLIS));
  }
}
