package com.emm.mygame.backend.learning.domain;

class InMemoryCardRepositoryTest extends CardRepositoryContractTest {

  private final CardRepository cards = new InMemoryCardRepository();

  @Override
  protected CardRepository cards() {
    return cards;
  }
}
