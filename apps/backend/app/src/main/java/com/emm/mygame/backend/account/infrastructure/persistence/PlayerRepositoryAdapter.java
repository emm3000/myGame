package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class PlayerRepositoryAdapter implements PlayerRepository {

  private final PlayerJpaRepository players;

  PlayerRepositoryAdapter(PlayerJpaRepository players) {
    this.players = players;
  }

  @Override
  public Optional<Player> find(PlayerId id) {
    return players.findById(id.value()).map(PlayerMapper::toDomain);
  }

  @Override
  public void lock(PlayerId id) {
    players.lock(id.value());
  }

  @Override
  public void save(Player player) {
    players.save(PlayerMapper.toEntity(player));
  }
}
