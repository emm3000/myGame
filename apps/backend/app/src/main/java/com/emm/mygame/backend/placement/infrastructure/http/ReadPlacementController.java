package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.placement.application.readplacement.ReadPlacement;
import com.emm.mygame.backend.placement.application.readplacement.ReadPlacementCommand;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RegisterReflectionForBinding({
  OfferedPlacementResponse.class,
  AskingPlacementResponse.class,
  ClosedPlacementResponse.class
})
class ReadPlacementController {

  private final ReadPlacement readPlacement;

  ReadPlacementController(ReadPlacement readPlacement) {
    this.readPlacement = readPlacement;
  }

  @GetMapping("/placement")
  PlacementResponse readPlacement(@AuthenticationPrincipal Session session) {
    return PlacementResponse.of(
        readPlacement.execute(new ReadPlacementCommand(session.playerId())));
  }
}
