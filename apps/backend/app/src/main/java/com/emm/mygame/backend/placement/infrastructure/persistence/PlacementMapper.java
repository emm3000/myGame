package com.emm.mygame.backend.placement.infrastructure.persistence;

import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.util.List;

final class PlacementMapper {

  private PlacementMapper() {}

  static Placement toSkipped(PlacementEntity entity) {
    return new SkippedPlacement(entity.decidedAt());
  }

  static Placement toTaken(PlacementEntity entity, List<PlacementWordEntity> wordsInOrder) {
    return new TakenPlacement(
        entity.decidedAt(), PlacementWordMapper.toDomain(wordsInOrder), List.of());
  }
}
