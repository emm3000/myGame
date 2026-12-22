package com.emm.mygame.backend.placement.application.answerplacement;

import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.PlacementBandNotAskedException;
import com.emm.mygame.backend.placement.domain.PlacementQuestions;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.PlacementViews;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnswerPlacement {

  private final PlayerRepository players;
  private final PlacementRepository placements;
  private final BandStartRepository bandStarts;
  private final PlacementQuestions questions;
  private final PlacementViews views;
  private final Clock clock;

  public AnswerPlacement(
      PlayerRepository players,
      PlacementRepository placements,
      BandStartRepository bandStarts,
      PlacementQuestions questions,
      PlacementViews views,
      Clock clock) {
    this.players = players;
    this.placements = placements;
    this.bandStarts = bandStarts;
    this.questions = questions;
    this.views = views;
    this.clock = clock;
  }

  @Transactional
  public PlacementView execute(AnswerPlacementCommand command) {
    PlayerId playerId = command.playerId();
    players.lock(playerId);
    TakenPlacement placement = takenPlacementOf(playerId);
    PlacementSample asked =
        placement
            .askedSample(bandStarts.findStarts(playerId))
            .filter(sample -> sample.band() == command.band())
            .orElseThrow(PlacementBandNotAskedException::new);
    int rightCount =
        command.answers().countRightAnswers(questions.buildQuestions(asked, scaffoldOf(playerId)));
    var score = new PlacementScore(command.band(), rightCount, clock.instant());
    placements.addScore(playerId, score);
    return views.buildView(playerId, placement.scoredWith(score));
  }

  private TakenPlacement takenPlacementOf(PlayerId playerId) {
    return placements
        .find(playerId)
        .filter(TakenPlacement.class::isInstance)
        .map(TakenPlacement.class::cast)
        .orElseThrow(PlacementBandNotAskedException::new);
  }

  private Scaffold scaffoldOf(PlayerId playerId) {
    return players.find(playerId).map(Player::scaffold).orElseThrow();
  }
}
