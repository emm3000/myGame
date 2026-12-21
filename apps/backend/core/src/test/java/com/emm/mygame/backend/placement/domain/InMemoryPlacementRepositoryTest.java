package com.emm.mygame.backend.placement.domain;

class InMemoryPlacementRepositoryTest extends PlacementRepositoryContractTest {

  private final PlacementRepository placements = new InMemoryPlacementRepository();

  @Override
  protected PlacementRepository placements() {
    return placements;
  }
}
