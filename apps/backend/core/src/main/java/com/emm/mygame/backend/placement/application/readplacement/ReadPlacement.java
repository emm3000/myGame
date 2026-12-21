package com.emm.mygame.backend.placement.application.readplacement;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.OfferedPlacement;
import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReadPlacement {

  private final PlayerRepository players;
  private final PlacementRepository placements;
  private final BandStartRepository bandStarts;
  private final PlacementOffer offer;

  public ReadPlacement(
      PlayerRepository players,
      PlacementRepository placements,
      BandStartRepository bandStarts,
      PlacementOffer offer) {
    this.players = players;
    this.placements = placements;
    this.bandStarts = bandStarts;
    this.offer = offer;
  }

  @Transactional
  public PlacementView execute(ReadPlacementCommand command) {
    players.lock(command.playerId());
    return placements
        .find(command.playerId())
        .map(ReadPlacement::viewOf)
        .orElseGet(() -> viewWithoutPlacement(command.playerId()));
  }

  private static PlacementView viewOf(Placement placement) {
    return switch (placement) {
      case SkippedPlacement _ -> new ClosedPlacement();
      case TakenPlacement _ ->
          throw new IllegalStateException("A taken placement cannot be asked yet");
    };
  }

  private PlacementView viewWithoutPlacement(PlayerId playerId) {
    boolean isOffered = offer.isOpenTo(bandStarts.startsOf(playerId));
    return isOffered ? new OfferedPlacement() : new ClosedPlacement();
  }
}
