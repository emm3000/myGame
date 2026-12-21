package com.emm.mygame.backend.account.domain;

import java.time.Instant;
import java.util.Optional;

public interface PlayerRepository {

  Optional<Player> find(PlayerId id);

  void add(Player player, PasswordHash passwordHash, Instant createdAt);

  void lock(PlayerId id);

  void save(Player player);

  void storePasswordHash(PlayerId id, PasswordHash hash);
}
