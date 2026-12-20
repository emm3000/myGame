package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "players")
@DynamicUpdate
class PlayerEntity {

  @Id private UUID id;

  @Convert(converter = ScaffoldConverter.class)
  @ColumnTransformer(write = "?::scaffold")
  private Scaffold scaffold;

  private Instant emailVerifiedAt;

  protected PlayerEntity() {}

  PlayerEntity(UUID id, Scaffold scaffold, Instant emailVerifiedAt) {
    this.id = id;
    this.scaffold = scaffold;
    this.emailVerifiedAt = emailVerifiedAt;
  }

  UUID id() {
    return id;
  }

  Scaffold scaffold() {
    return scaffold;
  }

  Instant emailVerifiedAt() {
    return emailVerifiedAt;
  }
}
