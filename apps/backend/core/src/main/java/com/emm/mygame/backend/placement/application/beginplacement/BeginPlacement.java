package com.emm.mygame.backend.placement.application.beginplacement;

import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.placement.domain.PlacementAdmission;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.PlacementViews;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import com.emm.mygame.backend.platform.domain.RandomSource;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BeginPlacement {

  private final PlayerRepository players;
  private final PlacementRepository placements;
  private final PlacementAdmission admission;
  private final PlacementOffer offer;
  private final PlacementViews views;
  private final RandomSource random;
  private final Clock clock;

  public BeginPlacement(
      PlayerRepository players,
      PlacementRepository placements,
      PlacementAdmission admission,
      PlacementOffer offer,
      PlacementViews views,
      RandomSource random,
      Clock clock) {
    this.players = players;
    this.placements = placements;
    this.admission = admission;
    this.offer = offer;
    this.views = views;
    this.random = random;
    this.clock = clock;
  }

  @Transactional
  public PlacementView execute(BeginPlacementCommand command) {
    players.lock(command.playerId());
    admission.admit(command.playerId());
    var placement = new TakenPlacement(clock.instant(), offer.samplesDrawnWith(random), List.of());
    placements.add(command.playerId(), placement);
    return views.buildView(command.playerId(), placement);
  }
}
