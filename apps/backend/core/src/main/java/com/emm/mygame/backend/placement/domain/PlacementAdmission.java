package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;

public class PlacementAdmission {

  private final PlacementRepository placements;
  private final BandStartRepository bandStarts;
  private final PlacementOffer offer;

  public PlacementAdmission(
      PlacementRepository placements, BandStartRepository bandStarts, PlacementOffer offer) {
    this.placements = placements;
    this.bandStarts = bandStarts;
    this.offer = offer;
  }

  public void admit(PlayerId playerId) {
    if (placements.find(playerId).isPresent()) {
      throw new PlacementAlreadyTakenException();
    }
    if (!offer.isOfferedAfter(bandStarts.findStarts(playerId))) {
      throw new PlacementNotOfferedException();
    }
  }
}
