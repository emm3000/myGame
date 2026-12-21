package com.emm.mygame.backend.learning.infrastructure.persistence;

import jakarta.persistence.Tuple;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;

interface LearnerJpaRepository extends Repository<CardEntity, CardId> {

  @NativeQuery(
      """
      select
        (
          select cast(coalesce(json_agg(json_build_object(
            'wordId', word_id,
            'state', state,
            'step', step,
            'stability', stability,
            'difficulty', difficulty,
            'lastReviewAt', last_review_at,
            'lastRating', last_rating,
            'enteredAt', entered_at,
            'retainedAt', retained_at) order by word_id collate "C"), '[]') as text)
          from cards where player_id = player.id
        ) as cards,
        array(
          select lesson_id from retained_lessons where player_id = player.id
          order by lesson_id collate "C"
        ) as retained_lesson_ids,
        (
          select cast(coalesce(json_agg(json_build_object(
            'band', band,
            'startedAt', started_at) order by band), '[]') as text)
          from band_starts where player_id = player.id
        ) as band_starts,
        (
          select cast(coalesce(json_agg(json_build_object(
            'band', band,
            'score', score,
            'takenAt', taken_at) order by band), '[]') as text)
          from placement_scores where player_id = player.id
        ) as placement_scores,
        cast(player.scaffold as text) as scaffold,
        player.scaffold_version
      from players player
      where player.id = :playerId
      """)
  Optional<Tuple> findLearner(UUID playerId);
}
