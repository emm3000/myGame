package com.emm.mygame.backend.learning.feedback.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface FeedbackRequestJpaRepository extends Repository<FeedbackRequestEntity, UUID> {

  Optional<FeedbackRequestEntity> findFirstByReadingAndKindIsNotNullOrderByAskedAt(String reading);

  List<CountedRequestRow> findByAskedAtAfter(Instant since);

  @Modifying
  @Query(
      """
      insert into FeedbackRequestEntity (id, playerId, wordId, sentence, reading, askedAt)
      values (:id, :playerId, :wordId, :sentence, :reading, :askedAt)
      """)
  void add(UUID id, UUID playerId, String wordId, String sentence, String reading, Instant askedAt);

  @Modifying
  @NativeQuery(
      """
      update sentence_feedback_requests
      set kind = cast(:kind as feedback_kind), correction = cast(:correction as text),
        model_id = :modelId, prompt_id = :promptId, served_model = :servedModel,
        prompt_tokens = :promptTokens, cached_tokens = :cachedTokens,
        completion_tokens = :completionTokens
      where id = :id and kind is null and failure is null
      """)
  void storeAnswer(
      UUID id,
      String kind,
      String correction,
      String modelId,
      String promptId,
      String servedModel,
      int promptTokens,
      int cachedTokens,
      int completionTokens);

  @Modifying
  @Query(
      """
      update FeedbackRequestEntity set failure = :failure
      where id = :id and kind is null and failure is null
      """)
  void storeFailure(UUID id, String failure);
}
