package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;

final class PlayerMapper {

  private PlayerMapper() {}

  static Player toDomain(PlayerEntity entity) {
    return new Player(new PlayerId(entity.id()), entity.scaffold(), entity.emailVerifiedAt());
  }

  static PlayerEntity toEntity(Player player) {
    return new PlayerEntity(
        player.id().value(), player.scaffold(), player.emailVerifiedAt().orElse(null));
  }
}
