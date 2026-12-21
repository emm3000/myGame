package com.emm.mygame.backend.platform.domain;

class InMemoryRandomSourceTest extends RandomSourceContractTest {

  @Override
  protected RandomSource random() {
    return new InMemoryRandomSource();
  }
}
