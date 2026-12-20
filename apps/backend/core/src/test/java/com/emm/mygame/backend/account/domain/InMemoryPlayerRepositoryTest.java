package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

class InMemoryPlayerRepositoryTest extends PlayerRepositoryContractTest {

  private final PlayerRepository players = new InMemoryPlayerRepository();

  @Override
  protected PlayerRepository players() {
    return players;
  }

  @Override
  protected void register(PlayerId id, Scaffold scaffold) {
    players.save(new Player(id, scaffold));
  }
}
