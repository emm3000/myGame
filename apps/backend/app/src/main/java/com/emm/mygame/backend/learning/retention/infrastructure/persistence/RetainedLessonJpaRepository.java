package com.emm.mygame.backend.learning.retention.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;

interface RetainedLessonJpaRepository extends Repository<RetainedLessonEntity, RetainedLessonId> {

  @NativeQuery(
      """
      select player_id, lesson_id, retained_at from retained_lessons
      where player_id = :playerId
      order by retained_at, lesson_id collate "C"
      """)
  List<RetainedLessonEntity> findRetainedLessons(UUID playerId);

  @Modifying
  @NativeQuery(
      """
      insert into retained_lessons (player_id, lesson_id, retained_at)
      values (:playerId, :lessonId, :retainedAt)
      on conflict (player_id, lesson_id) do nothing
      """)
  void addIfAbsent(UUID playerId, String lessonId, Instant retainedAt);
}
