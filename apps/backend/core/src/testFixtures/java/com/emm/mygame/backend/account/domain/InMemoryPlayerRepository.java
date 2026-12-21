package com.emm.mygame.backend.account.domain;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryPlayerRepository implements PlayerRepository {

  private final Map<PlayerId, Player> players = new HashMap<>();

  @Override
  public Optional<Player> find(PlayerId id) {
    return Optional.ofNullable(players.get(id)).map(InMemoryPlayerRepository::copyOf);
  }

  @Override
  public void lock(PlayerId id) {}

  @Override
  public void save(Player player) {
    players.put(player.id(), copyOf(player));
  }

  private static Player copyOf(Player player) {
    return new Player(player.id(), player.scaffold(), player.emailVerifiedAt().orElse(null));
  }
}
