package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.Optional;

public interface PlayerRepository {

  Optional<Player> find(PlayerId id);

  Optional<PlayerId> findId(String email);

  Optional<PlayerCredentials> findCredentials(String email);

  void add(Player player, PasswordHash passwordHash, Instant createdAt);

  void lock(PlayerId id);

  void save(Player player);

  void storePasswordHash(PlayerId id, PasswordHash hash);

  Optional<Player> storeScaffold(PlayerId id, Scaffold scaffold);
}
