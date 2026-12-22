package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryPendingReviewRepository implements PendingReviewRepository {

  private final Map<PlayerId, Map<String, PendingReview>> pendingReviews = new HashMap<>();

  @Override
  public Optional<PendingReview> find(PlayerId playerId, String wordId) {
    return Optional.ofNullable(findPendingReviews(playerId).get(wordId));
  }

  @Override
  public Map<String, PendingReview> findPendingReviews(PlayerId playerId) {
    return Map.copyOf(pendingReviews.getOrDefault(playerId, Map.of()));
  }

  @Override
  public void saveAll(PlayerId playerId, Map<String, PendingReview> saved) {
    Map<String, PendingReview> stored =
        pendingReviews.computeIfAbsent(playerId, _ -> new HashMap<>());
    saved.forEach((wordId, pendingReview) ->
        stored.merge(wordId, pendingReview, InMemoryPendingReviewRepository::keepingItsFrame));
  }

  @Override
  public void delete(PlayerId playerId, String wordId) {
    pendingReviews.getOrDefault(playerId, new HashMap<>()).remove(wordId);
  }

  private static PendingReview keepingItsFrame(PendingReview stored, PendingReview saved) {
    return new PendingReview(
        saved.isHintShown(),
        stored.shownFrame().or(saved::shownFrame).orElse(null),
        saved.nearMissAnswer().orElse(null),
        saved.typedSentence().orElse(null));
  }
}
