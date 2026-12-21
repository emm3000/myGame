package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.placement.application.skipplacement.SkipPlacement;
import com.emm.mygame.backend.placement.application.skipplacement.SkipPlacementCommand;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SkipPlacementController {

  private final SkipPlacement skipPlacement;

  SkipPlacementController(SkipPlacement skipPlacement) {
    this.skipPlacement = skipPlacement;
  }

  @PostMapping("/placement/skip")
  PlacementResponse skip(@AuthenticationPrincipal Session session) {
    return PlacementResponse.of(
        skipPlacement.execute(new SkipPlacementCommand(session.playerId())));
  }
}
