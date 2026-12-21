package com.emm.mygame.backend.placement.infrastructure.persistence;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.util.List;

final class PlacementMapper {

  private PlacementMapper() {}

  static Placement toSkipped(PlacementEntity entity) {
    return new SkippedPlacement(entity.decidedAt());
  }

  static Placement toTaken(
      PlacementEntity entity,
      List<PlacementWordEntity> wordsInOrder,
      List<PlacementScoreEntity> scoresInOrder) {
    return new TakenPlacement(
        entity.decidedAt(),
        PlacementWordMapper.toDomain(wordsInOrder),
        scoresInOrder.stream().map(PlacementMapper::toScore).toList());
  }

  private static PlacementScore toScore(PlacementScoreEntity entity) {
    return new PlacementScore(Band.of(entity.id().band()), entity.score(), entity.takenAt());
  }
}
