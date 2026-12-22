package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import static java.util.stream.Collectors.toUnmodifiableMap;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class PendingReviewRepositoryAdapter implements PendingReviewRepository {

  private final PendingReviewJpaRepository pendingReviews;

  PendingReviewRepositoryAdapter(PendingReviewJpaRepository pendingReviews) {
    this.pendingReviews = pendingReviews;
  }

  @Override
  public Optional<PendingReview> find(PlayerId playerId, String wordId) {
    return pendingReviews
        .findById(new PendingReviewId(playerId.value(), wordId))
        .map(PendingReviewMapper::toDomain);
  }

  @Override
  public Map<String, PendingReview> findPendingReviews(PlayerId playerId) {
    return pendingReviews.findByIdPlayerId(playerId.value()).stream()
        .collect(toUnmodifiableMap(entity -> entity.id().wordId(), PendingReviewMapper::toDomain));
  }

  @Override
  @Transactional
  public void saveAll(PlayerId playerId, Map<String, PendingReview> saved) {
    if (saved.isEmpty()) {
      return;
    }
    List<String> wordIds = List.copyOf(saved.keySet());
    List<PendingReview> rows = wordIds.stream().map(saved::get).toList();
    pendingReviews.saveAll(
        playerId.value(),
        wordIds.toArray(String[]::new),
        rows.stream().map(PendingReview::isHintShown).toArray(Boolean[]::new),
        textsOf(rows, PendingReview::shownFrame),
        textsOf(rows, PendingReview::nearMissAnswer),
        textsOf(rows, PendingReview::typedSentence));
  }

  @Override
  @Transactional
  public void delete(PlayerId playerId, String wordId) {
    pendingReviews.delete(new PendingReviewId(playerId.value(), wordId));
  }

  private static String[] textsOf(
      List<PendingReview> rows, Function<PendingReview, Optional<String>> column) {
    return rows.stream().map(row -> column.apply(row).orElse(null)).toArray(String[]::new);
  }
}
