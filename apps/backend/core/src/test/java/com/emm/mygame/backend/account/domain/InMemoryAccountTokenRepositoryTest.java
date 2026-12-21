package com.emm.mygame.backend.account.domain;

class InMemoryAccountTokenRepositoryTest extends AccountTokenRepositoryContractTest {

  private final AccountTokenRepository accountTokens = new InMemoryAccountTokenRepository();

  @Override
  protected AccountTokenRepository accountTokens() {
    return accountTokens;
  }

  @Override
  protected void register(PlayerId id) {}
}
