package com.emm.mygame.backend.learning.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;

interface CardJpaRepository extends Repository<CardEntity, CardId> {

  List<CardEntity> findByIdPlayerId(UUID playerId);

  @Modifying(clearAutomatically = true)
  @NativeQuery(
      """
      insert into cards
        (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating,
         entered_at, retained_at)
      select :playerId, word_id, state, step, stability, difficulty, last_review_at, last_rating,
        entered_at, case when is_retained then last_review_at end
      from unnest(
        cast(:wordIds as text[]),
        cast(:states as memory_state[]),
        cast(:steps as integer[]),
        cast(:stabilities as double precision[]),
        cast(:difficulties as double precision[]),
        cast(:lastReviewsAt as timestamptz[]),
        cast(:lastRatings as memory_rating[]),
        cast(:enteredAt as timestamptz[]),
        cast(:areRetained as boolean[]))
        as card (word_id, state, step, stability, difficulty, last_review_at, last_rating,
          entered_at, is_retained)
      on conflict (player_id, word_id) do update set
        state = excluded.state,
        step = excluded.step,
        stability = excluded.stability,
        difficulty = excluded.difficulty,
        last_review_at = excluded.last_review_at,
        last_rating = excluded.last_rating,
        entered_at = excluded.entered_at,
        retained_at = excluded.retained_at
      """)
  void saveAll(
      UUID playerId,
      String[] wordIds,
      String[] states,
      @Nullable Integer[] steps,
      @Nullable Double[] stabilities,
      @Nullable Double[] difficulties,
      @Nullable Instant[] lastReviewsAt,
      @Nullable String[] lastRatings,
      Instant[] enteredAt,
      Boolean[] areRetained);
}
