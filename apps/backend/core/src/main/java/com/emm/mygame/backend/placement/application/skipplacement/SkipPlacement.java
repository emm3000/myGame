package com.emm.mygame.backend.placement.application.skipplacement;

import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.PlacementAdmission;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SkipPlacement {

  private final PlayerRepository players;
  private final PlacementRepository placements;
  private final PlacementAdmission admission;
  private final Clock clock;

  public SkipPlacement(
      PlayerRepository players,
      PlacementRepository placements,
      PlacementAdmission admission,
      Clock clock) {
    this.players = players;
    this.placements = placements;
    this.admission = admission;
    this.clock = clock;
  }

  @Transactional
  public PlacementView execute(SkipPlacementCommand command) {
    players.lock(command.playerId());
    admission.admit(command.playerId());
    placements.add(command.playerId(), new SkippedPlacement(clock.instant()));
    return new ClosedPlacement(List.of());
  }
}
