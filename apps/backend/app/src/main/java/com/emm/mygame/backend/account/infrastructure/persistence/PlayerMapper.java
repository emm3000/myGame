package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;

final class PlayerMapper {

  private PlayerMapper() {}

  static Player toDomain(PlayerEntity entity) {
    return new Player(
        new PlayerId(entity.id()),
        entity.email(),
        entity.scaffold(),
        entity.scaffoldVersion(),
        entity.emailVerifiedAt());
  }

  static PlayerEntity toEntity(Player player) {
    return new PlayerEntity(
        player.id().value(),
        player.email(),
        player.scaffold(),
        player.scaffoldVersion(),
        player.emailVerifiedAt().orElse(null));
  }
}
