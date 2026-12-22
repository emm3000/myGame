package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface PendingReviewJpaRepository extends Repository<PendingReviewEntity, PendingReviewId> {

  Optional<PendingReviewEntity> findById(PendingReviewId id);

  List<PendingReviewEntity> findByIdPlayerId(UUID playerId);

  @Modifying(clearAutomatically = true)
  @NativeQuery(
      """
      insert into pending_reviews
        (player_id, word_id, hint_shown, shown_frame, near_miss_answer, typed_sentence)
      select :playerId, word_id, hint_shown, shown_frame, near_miss_answer, typed_sentence
      from unnest(
        cast(:wordIds as text[]),
        cast(:hintsShown as boolean[]),
        cast(:shownFrames as text[]),
        cast(:nearMissAnswers as text[]),
        cast(:typedSentences as text[]))
        as pending_review (word_id, hint_shown, shown_frame, near_miss_answer, typed_sentence)
      on conflict (player_id, word_id) do update set
        hint_shown = excluded.hint_shown,
        shown_frame = coalesce(pending_reviews.shown_frame, excluded.shown_frame),
        near_miss_answer = excluded.near_miss_answer,
        typed_sentence = excluded.typed_sentence
      """)
  void saveAll(
      UUID playerId,
      String[] wordIds,
      Boolean[] hintsShown,
      String[] shownFrames,
      String[] nearMissAnswers,
      String[] typedSentences);

  @Modifying(clearAutomatically = true)
  @Query("delete from PendingReviewEntity where id = :id")
  void delete(PendingReviewId id);
}
