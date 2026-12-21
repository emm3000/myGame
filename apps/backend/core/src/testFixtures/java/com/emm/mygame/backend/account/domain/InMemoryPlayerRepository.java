package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryPlayerRepository implements PlayerRepository {

  private final Map<PlayerId, Player> players = new HashMap<>();

  public void register(PlayerId id, Scaffold scaffold) {
    players.put(id, new Player(id, scaffold, null));
  }

  @Override
  public Optional<Player> find(PlayerId id) {
    return Optional.ofNullable(players.get(id)).map(InMemoryPlayerRepository::copyOf);
  }

  @Override
  public void lock(PlayerId id) {}

  @Override
  public void save(Player player) {
    if (players.replace(player.id(), copyOf(player)) == null) {
      throw new IllegalStateException("No player registered as " + player.id());
    }
  }

  private static Player copyOf(Player player) {
    return new Player(player.id(), player.scaffold(), player.emailVerifiedAt().orElse(null));
  }
}
