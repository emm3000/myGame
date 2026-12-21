package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.account.domain.PlayerId;

class InMemoryLearnerReaderTest extends LearnerReaderContractTest {

  private final InMemoryLearnerReader learners = new InMemoryLearnerReader();

  @Override
  protected LearnerReader learners() {
    return learners;
  }

  @Override
  protected void store(PlayerId playerId, StoredLearner learner) {
    learners.store(playerId, learner);
  }
}
