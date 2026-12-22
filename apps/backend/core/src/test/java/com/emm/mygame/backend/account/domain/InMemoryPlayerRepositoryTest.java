package com.emm.mygame.backend.account.domain;

class InMemoryPlayerRepositoryTest extends PlayerRepositoryContractTest {

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();

  @Override
  protected PlayerRepository players() {
    return players;
  }

  @Override
  protected void register(Player player) {
    players.register(player);
  }

  @Override
  protected PasswordHash findPasswordHash(PlayerId id) {
    return players.findPasswordHash(id);
  }
}
