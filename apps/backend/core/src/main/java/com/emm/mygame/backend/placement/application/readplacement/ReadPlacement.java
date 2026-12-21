package com.emm.mygame.backend.placement.application.readplacement;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.AskingPlacement;
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.OfferedPlacement;
import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementQuestions;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementSample;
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
  private final PlacementQuestions questions;

  public ReadPlacement(
      PlayerRepository players,
      PlacementRepository placements,
      BandStartRepository bandStarts,
      PlacementOffer offer,
      PlacementQuestions questions) {
    this.players = players;
    this.placements = placements;
    this.bandStarts = bandStarts;
    this.offer = offer;
    this.questions = questions;
  }

  @Transactional
  public PlacementView execute(ReadPlacementCommand command) {
    players.lock(command.playerId());
    return placements
        .find(command.playerId())
        .map(placement -> viewOf(command.playerId(), placement))
        .orElseGet(() -> viewWithoutPlacement(command.playerId()));
  }

  private PlacementView viewOf(PlayerId playerId, Placement placement) {
    return switch (placement) {
      case SkippedPlacement _ -> new ClosedPlacement();
      case TakenPlacement taken -> viewOfTaken(playerId, taken);
    };
  }

  private PlacementView viewOfTaken(PlayerId playerId, TakenPlacement taken) {
    return taken
        .askedSample(bandStarts.startsOf(playerId))
        .map(asked -> viewAsking(asked, scaffoldOf(playerId)))
        .orElseGet(ClosedPlacement::new);
  }

  private PlacementView viewAsking(PlacementSample asked, Scaffold scaffold) {
    return new AskingPlacement(asked.band(), questions.questionsOf(asked, scaffold), scaffold);
  }

  private Scaffold scaffoldOf(PlayerId playerId) {
    return players.find(playerId).map(Player::scaffold).orElseThrow();
  }

  private PlacementView viewWithoutPlacement(PlayerId playerId) {
    boolean isOffered = offer.isOpenTo(bandStarts.startsOf(playerId));
    return isOffered ? new OfferedPlacement() : new ClosedPlacement();
  }
}
