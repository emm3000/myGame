package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import java.util.Locale;
import java.util.UUID;

record PlayerResponse(
    UUID id,
    String email,
    boolean emailVerified,
    String scaffold,
    int scaffoldVersion,
    String chromePhase) {

  static PlayerResponse of(Player player, ChromePhase chromePhase) {
    return new PlayerResponse(
        player.id().value(),
        player.email(),
        player.emailVerifiedAt().isPresent(),
        player.scaffold().name().toLowerCase(Locale.ROOT),
        player.scaffoldVersion(),
        chromePhase.name().toLowerCase(Locale.ROOT));
  }

  @Override
  public String toString() {
    return "PlayerResponse[id=" + id + ", email=redacted]";
  }
}
