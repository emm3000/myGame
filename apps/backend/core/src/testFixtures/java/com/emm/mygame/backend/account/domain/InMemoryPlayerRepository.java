package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class InMemoryPlayerRepository implements PlayerRepository {

  private final Map<PlayerId, Player> players = new HashMap<>();
  private final Map<PlayerId, PasswordHash> passwordHashes = new HashMap<>();

  public void register(Player player) {
    players.put(player.id(), copyOf(player, player.scaffoldVersion()));
  }

  @Override
  public Optional<Player> find(PlayerId id) {
    return Optional.ofNullable(players.get(id))
        .map(player -> copyOf(player, player.scaffoldVersion()));
  }

  @Override
  public Optional<PlayerId> findId(String email) {
    return findCredentials(email).map(stored -> stored.player().id());
  }

  @Override
  public Optional<PlayerCredentials> findCredentials(String email) {
    return players.values().stream()
        .filter(player -> isSameEmail(player.email(), email))
        .findFirst()
        .map(player ->
            new PlayerCredentials(
                copyOf(player, player.scaffoldVersion()), passwordHashes.get(player.id())));
  }

  @Override
  public void add(Player player, PasswordHash passwordHash, Instant createdAt) {
    if (players.containsKey(player.id())) {
      throw new IllegalStateException("A player is already registered as " + player.id());
    }
    if (players.values().stream().anyMatch(stored -> isSameEmail(stored.email(), player.email()))) {
      throw new EmailTakenException();
    }
    register(new Player(player.id(), player.email(), player.scaffold(), 0, null));
    passwordHashes.put(player.id(), passwordHash);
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

  @Override
  public void storePasswordHash(PlayerId id, PasswordHash hash) {
    if (!players.containsKey(id)) {
      throw new IllegalStateException("No player registered as " + id);
    }
    passwordHashes.put(id, hash);
  }

  @Override
  public Optional<Player> storeScaffold(PlayerId id, Scaffold scaffold) {
    return find(id)
        .map(player -> {
          var changed =
              new Player(
                  id,
                  player.email(),
                  scaffold,
                  player.scaffoldVersion() + 1,
                  player.emailVerifiedAt().orElse(null));
          register(changed);
          return changed;
        });
  }

  public PasswordHash findPasswordHash(PlayerId id) {
    return passwordHashes.get(id);
  }

  private static boolean isSameEmail(String stored, String asked) {
    return stored.toLowerCase(Locale.ROOT).equals(asked.toLowerCase(Locale.ROOT));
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
