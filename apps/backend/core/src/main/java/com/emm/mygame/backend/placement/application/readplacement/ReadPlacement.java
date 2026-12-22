package com.emm.mygame.backend.placement.application.readplacement;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.OfferedPlacement;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.PlacementViews;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReadPlacement {

  private final PlayerRepository players;
  private final PlacementRepository placements;
  private final BandStartRepository bandStarts;
  private final PlacementOffer offer;
  private final PlacementViews views;

  public ReadPlacement(
      PlayerRepository players,
      PlacementRepository placements,
      BandStartRepository bandStarts,
      PlacementOffer offer,
      PlacementViews views) {
    this.players = players;
    this.placements = placements;
    this.bandStarts = bandStarts;
    this.offer = offer;
    this.views = views;
  }

  @Transactional
  public PlacementView execute(ReadPlacementCommand command) {
    players.lock(command.playerId());
    return placements
        .find(command.playerId())
        .map(placement -> views.buildView(command.playerId(), placement))
        .orElseGet(() -> viewWithoutPlacement(command.playerId()));
  }

  private PlacementView viewWithoutPlacement(PlayerId playerId) {
    boolean isOffered = offer.isOfferedAfter(bandStarts.findStarts(playerId));
    return isOffered ? new OfferedPlacement() : new ClosedPlacement(List.of());
  }
}
