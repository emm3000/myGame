package com.emm.mygame.backend.learning.curriculum.domain;

import com.emm.mygame.backend.account.domain.PlayerId;

class InMemoryBandStartRepositoryTest extends BandStartRepositoryContractTest {

  private final InMemoryBandStartRepository starts = new InMemoryBandStartRepository();

  @Override
  protected BandStartRepository starts() {
    return starts;
  }

  @Override
  protected void store(PlayerId playerId, BandStart start) {
    starts.store(playerId, start);
  }
}
