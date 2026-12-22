package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.Map;
import java.util.Optional;

public interface PendingReviewRepository {

  Optional<PendingReview> find(PlayerId playerId, String wordId);

  Map<String, PendingReview> findPendingReviews(PlayerId playerId);

  void saveAll(PlayerId playerId, Map<String, PendingReview> pendingReviews);

  void delete(PlayerId playerId, String wordId);
}
