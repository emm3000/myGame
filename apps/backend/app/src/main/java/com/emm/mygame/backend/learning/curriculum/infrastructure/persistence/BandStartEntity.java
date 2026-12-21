package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "band_starts")
class BandStartEntity {

  @EmbeddedId private BandStartId id;
  private Instant startedAt;

  protected BandStartEntity() {}

  BandStartId id() {
    return id;
  }

  Instant startedAt() {
    return startedAt;
  }
}
