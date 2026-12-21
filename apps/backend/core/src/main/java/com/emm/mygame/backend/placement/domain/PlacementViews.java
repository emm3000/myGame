package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public class PlacementViews {

  private final PlayerRepository players;
  private final BandStartRepository bandStarts;
  private final PlacementQuestions questions;

  public PlacementViews(
      PlayerRepository players, BandStartRepository bandStarts, PlacementQuestions questions) {
    this.players = players;
    this.bandStarts = bandStarts;
    this.questions = questions;
  }

  public PlacementView viewOf(PlayerId playerId, Placement placement) {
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
}
