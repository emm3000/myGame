package com.emm.mygame.backend.placement.infrastructure.persistence;

import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "placements")
class PlacementEntity {

  @Id private UUID playerId;

  @Convert(converter = PlacementKindConverter.class)
  private PlacementKind kind;

  private Instant decidedAt;

  protected PlacementEntity() {}

  PlacementKind kind() {
    return kind;
  }

  Instant decidedAt() {
    return decidedAt;
  }
}
