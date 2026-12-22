package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.EmailTakenException;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerCredentials;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.Optional;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
class PlayerRepositoryAdapter implements PlayerRepository {

  private static final String EMAIL_INDEX = "players_email_unique";

  private final PlayerJpaRepository players;

  PlayerRepositoryAdapter(PlayerJpaRepository players) {
    this.players = players;
  }

  @Override
  public Optional<Player> find(PlayerId id) {
    return players.findById(id.value()).map(PlayerMapper::toDomain);
  }

  @Override
  public Optional<PlayerId> findId(String email) {
    return players.findIdByEmail(email).map(PlayerId::new);
  }

  @Override
  public Optional<PlayerCredentials> findCredentials(String email) {
    return players
        .findByEmail(email)
        .map(stored ->
            new PlayerCredentials(
                PlayerMapper.toDomain(stored), new PasswordHash(stored.passwordHash())));
  }

  @Override
  public void add(Player player, PasswordHash passwordHash, Instant createdAt) {
    try {
      players.add(
          player.id().value(),
          player.email(),
          passwordHash.value(),
          createdAt,
          ScaffoldConverter.toLabel(player.scaffold()));
    } catch (DataIntegrityViolationException failure) {
      if (isEmailTaken(failure)) {
        throw new EmailTakenException();
      }
      throw failure;
    }
  }

  @Override
  public void lock(PlayerId id) {
    players.lock(id.value());
  }

  @Override
  public void save(Player player) {
    players.save(PlayerMapper.toEntity(player));
  }

  @Override
  public void storePasswordHash(PlayerId id, PasswordHash hash) {
    players.storePasswordHash(id.value(), hash.value());
  }

  @Override
  public Optional<Player> storeScaffold(PlayerId id, Scaffold scaffold) {
    return players
        .storeScaffold(id.value(), ScaffoldConverter.toLabel(scaffold))
        .map(PlayerMapper::toDomain);
  }

  private static boolean isEmailTaken(DataIntegrityViolationException failure) {
    return failure.getMostSpecificCause() instanceof PSQLException refused
        && refused.getServerErrorMessage() instanceof ServerErrorMessage fields
        && EMAIL_INDEX.equals(fields.getConstraint());
  }
}
