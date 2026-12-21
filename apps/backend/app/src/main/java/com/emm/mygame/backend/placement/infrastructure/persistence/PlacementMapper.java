package com.emm.mygame.backend.placement.infrastructure.persistence;

import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;

final class PlacementMapper {

  private PlacementMapper() {}

  static Placement toDomain(PlacementEntity entity) {
    return switch (entity.kind()) {
      case SKIPPED -> new SkippedPlacement(entity.decidedAt());
      case TAKEN -> throw new IllegalStateException("A taken placement cannot be read yet");
    };
  }
}
