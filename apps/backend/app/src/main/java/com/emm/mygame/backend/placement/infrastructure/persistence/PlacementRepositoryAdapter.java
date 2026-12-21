package com.emm.mygame.backend.placement.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.PlacementAlreadyStoredException;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
class PlacementRepositoryAdapter implements PlacementRepository {

  private final PlacementJpaRepository placements;

  PlacementRepositoryAdapter(PlacementJpaRepository placements) {
    this.placements = placements;
  }

  @Override
  public Optional<Placement> find(PlayerId playerId) {
    return placements.findById(playerId.value()).map(PlacementMapper::toDomain);
  }

  @Override
  public void add(PlayerId playerId, Placement placement) {
    switch (placement) {
      case SkippedPlacement(Instant skippedAt) ->
          insert(playerId, PlacementKind.SKIPPED, skippedAt);
    }
  }

  private void insert(PlayerId playerId, PlacementKind kind, Instant decidedAt) {
    int inserted =
        placements.addIfAbsent(playerId.value(), PlacementKindConverter.labelOf(kind), decidedAt);
    if (inserted == 0) {
      throw new PlacementAlreadyStoredException();
    }
  }
}
