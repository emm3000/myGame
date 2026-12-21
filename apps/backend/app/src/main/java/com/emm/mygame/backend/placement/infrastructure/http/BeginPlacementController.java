package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.placement.application.beginplacement.BeginPlacement;
import com.emm.mygame.backend.placement.application.beginplacement.BeginPlacementCommand;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BeginPlacementController {

  private final BeginPlacement beginPlacement;

  BeginPlacementController(BeginPlacement beginPlacement) {
    this.beginPlacement = beginPlacement;
  }

  @PostMapping("/placement")
  PlacementResponse begin(@AuthenticationPrincipal Session session) {
    return PlacementResponse.of(
        beginPlacement.execute(new BeginPlacementCommand(session.playerId())));
  }
}
