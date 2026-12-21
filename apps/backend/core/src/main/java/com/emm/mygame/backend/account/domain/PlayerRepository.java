package com.emm.mygame.backend.account.domain;

import java.util.Optional;

public interface PlayerRepository {

  Optional<Player> find(PlayerId id);

  void lock(PlayerId id);

  void save(Player player);
}
