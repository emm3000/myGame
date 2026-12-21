package com.emm.mygame.backend.account.domain;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryPlayerRepository implements PlayerRepository {

  private final Map<PlayerId, Player> players = new HashMap<>();

  public void register(Player player) {
    players.put(player.id(), copyOf(player, player.scaffoldVersion()));
  }

  @Override
  public Optional<Player> find(PlayerId id) {
    return Optional.ofNullable(players.get(id))
        .map(player -> copyOf(player, player.scaffoldVersion()));
  }

  @Override
  public void lock(PlayerId id) {}

  @Override
  public void save(Player player) {
    Player stored = players.get(player.id());
    if (stored == null) {
      throw new IllegalStateException("No player registered as " + player.id());
    }
    players.put(player.id(), copyOf(player, stored.scaffoldVersion()));
  }

  private static Player copyOf(Player player, int scaffoldVersion) {
    return new Player(
        player.id(),
        player.email(),
        player.scaffold(),
        scaffoldVersion,
        player.emailVerifiedAt().orElse(null));
  }
}
