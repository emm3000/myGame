package com.emm.mygame.backend.learning.reviews.domain;

class InMemoryPendingReviewRepositoryTest extends PendingReviewRepositoryContractTest {

  private final PendingReviewRepository pendingReviews = new InMemoryPendingReviewRepository();

  @Override
  protected PendingReviewRepository pendingReviews() {
    return pendingReviews;
  }
}
