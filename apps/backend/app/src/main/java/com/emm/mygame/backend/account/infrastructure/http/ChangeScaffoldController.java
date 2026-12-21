package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhase;
import com.emm.mygame.backend.account.application.readchromephase.ReadChromePhaseCommand;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import jakarta.validation.Valid;
import java.util.Locale;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ChangeScaffoldController {

  private final PlayerRepository players;
  private final ReadChromePhase readChromePhase;

  ChangeScaffoldController(PlayerRepository players, ReadChromePhase readChromePhase) {
    this.players = players;
    this.readChromePhase = readChromePhase;
  }

  @PutMapping("/player/scaffold")
  PlayerResponse changeScaffold(
      @AuthenticationPrincipal Session session, @Valid @RequestBody ChangeScaffoldRequest request) {
    Scaffold scaffold = Scaffold.valueOf(request.scaffold().toUpperCase(Locale.ROOT));
    Player changed = players.storeScaffold(session.playerId(), scaffold).orElseThrow();
    ChromePhase chromePhase =
        readChromePhase.execute(new ReadChromePhaseCommand(changed.id(), changed.scaffold()));
    return PlayerResponse.of(changed, chromePhase);
  }
}
