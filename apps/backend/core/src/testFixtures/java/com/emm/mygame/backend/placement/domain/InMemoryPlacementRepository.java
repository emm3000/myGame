package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryPlacementRepository implements PlacementRepository {

  private final Map<PlayerId, Placement> placements = new HashMap<>();

  @Override
  public Optional<Placement> find(PlayerId playerId) {
    return Optional.ofNullable(placements.get(playerId));
  }

  @Override
  public void add(PlayerId playerId, Placement placement) {
    if (placements.putIfAbsent(playerId, placement) != null) {
      throw new PlacementAlreadyStoredException();
    }
  }
}
