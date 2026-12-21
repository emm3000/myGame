package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhase;
import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhaseCommand;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReadSessionController {

  private final PlayerRepository players;
  private final ReadChromePhase readChromePhase;

  ReadSessionController(PlayerRepository players, ReadChromePhase readChromePhase) {
    this.players = players;
    this.readChromePhase = readChromePhase;
  }

  @GetMapping("/auth/session")
  PlayerResponse readSession(@AuthenticationPrincipal Session session) {
    Player player = players.find(session.playerId()).orElseThrow();
    ChromePhase chromePhase =
        readChromePhase.execute(new ReadChromePhaseCommand(player.id(), player.scaffold()));
    return PlayerResponse.of(player, chromePhase);
  }
}
