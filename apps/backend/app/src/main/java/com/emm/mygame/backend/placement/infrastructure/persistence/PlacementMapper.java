package com.emm.mygame.backend.placement.infrastructure.persistence;

import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.util.List;

final class PlacementMapper {

  private PlacementMapper() {}

  static Placement toDomain(PlacementEntity entity, List<PlacementWordEntity> wordsInOrder) {
    return switch (entity.kind()) {
      case SKIPPED -> new SkippedPlacement(entity.decidedAt());
      case TAKEN ->
          new TakenPlacement(
              entity.decidedAt(), PlacementWordMapper.toDomain(wordsInOrder), List.of());
    };
  }
}
