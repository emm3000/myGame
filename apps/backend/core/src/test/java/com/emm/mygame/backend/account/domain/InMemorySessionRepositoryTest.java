package com.emm.mygame.backend.account.domain;

class InMemorySessionRepositoryTest extends SessionRepositoryContractTest {

  private final SessionRepository sessions = new InMemorySessionRepository();

  @Override
  protected SessionRepository sessions() {
    return sessions;
  }

  @Override
  protected void register(PlayerId id) {}
}
