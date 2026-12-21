package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.Optional;

public interface PlacementRepository {

  Optional<Placement> find(PlayerId playerId);

  void add(PlayerId playerId, Placement placement);

  void addScore(PlayerId playerId, PlacementScore score);
}
