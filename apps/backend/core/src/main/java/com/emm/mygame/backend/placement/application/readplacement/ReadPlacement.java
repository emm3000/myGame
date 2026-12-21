package com.emm.mygame.backend.placement.application.readplacement;

import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.OfferedPlacement;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReadPlacement {

  private final PlayerRepository players;
  private final BandStartRepository bandStarts;
  private final PlacementOffer offer;

  public ReadPlacement(
      PlayerRepository players, BandStartRepository bandStarts, PlacementOffer offer) {
    this.players = players;
    this.bandStarts = bandStarts;
    this.offer = offer;
  }

  @Transactional
  public PlacementView execute(ReadPlacementCommand command) {
    players.lock(command.playerId());
    boolean isOffered = offer.isOpenTo(bandStarts.startsOf(command.playerId()));
    return isOffered ? new OfferedPlacement() : new ClosedPlacement();
  }
}
