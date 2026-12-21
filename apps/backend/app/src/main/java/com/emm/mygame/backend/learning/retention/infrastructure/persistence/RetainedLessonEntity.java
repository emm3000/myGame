package com.emm.mygame.backend.learning.retention.infrastructure.persistence;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "retained_lessons")
class RetainedLessonEntity {

  @EmbeddedId private RetainedLessonId id;
  private Instant retainedAt;

  protected RetainedLessonEntity() {}

  RetainedLessonId id() {
    return id;
  }

  Instant retainedAt() {
    return retainedAt;
  }
}
