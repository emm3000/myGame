package com.emm.mygame.backend.learning.curriculum.domain;

class InMemoryBandStartRepositoryTest extends BandStartRepositoryContractTest {

  private final BandStartRepository starts = new InMemoryBandStartRepository();

  @Override
  protected BandStartRepository starts() {
    return starts;
  }
}
