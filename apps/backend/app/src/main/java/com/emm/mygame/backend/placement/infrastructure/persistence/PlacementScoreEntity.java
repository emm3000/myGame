package com.emm.mygame.backend.placement.infrastructure.persistence;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "placement_scores")
class PlacementScoreEntity {

  @EmbeddedId private PlacementScoreId id;
  private int score;
  private Instant takenAt;

  protected PlacementScoreEntity() {}

  PlacementScoreId id() {
    return id;
  }

  int score() {
    return score;
  }

  Instant takenAt() {
    return takenAt;
  }
}
