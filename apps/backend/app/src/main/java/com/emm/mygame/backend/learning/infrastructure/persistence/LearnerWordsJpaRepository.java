package com.emm.mygame.backend.learning.infrastructure.persistence;

import jakarta.persistence.Tuple;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;

interface LearnerWordsJpaRepository extends Repository<CardEntity, CardId> {

  @NativeQuery(
      """
      select
        cast(player.scaffold as text) as scaffold,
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
        (
          select cast(coalesce(json_agg(json_build_object(
            'wordId', word_id,
            'rating', rating,
            'reviewedAt', reviewed_at) order by recency), '[]') as text)
          from (
            select word_id, rating, reviewed_at,
              row_number() over (
                partition by word_id order by reviewed_at desc, id desc) as recency
            from review_log where player_id = player.id
          ) as logged
          where recency <= :reviewsPerWord
        ) as latest_reviews
      from players player
      where player.id = :playerId
      """)
  Optional<Tuple> findLearnerWords(UUID playerId, int reviewsPerWord);
}
