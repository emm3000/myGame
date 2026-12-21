package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import jakarta.persistence.Column;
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
  private String email;

  @Convert(converter = ScaffoldConverter.class)
  @ColumnTransformer(write = "?::scaffold")
  private Scaffold scaffold;

  @Column(updatable = false)
  private int scaffoldVersion;

  private Instant emailVerifiedAt;

  @Column(insertable = false, updatable = false)
  private String passwordHash;

  protected PlayerEntity() {}

  PlayerEntity(
      UUID id, String email, Scaffold scaffold, int scaffoldVersion, Instant emailVerifiedAt) {
    this.id = id;
    this.email = email;
    this.scaffold = scaffold;
    this.scaffoldVersion = scaffoldVersion;
    this.emailVerifiedAt = emailVerifiedAt;
  }

  UUID id() {
    return id;
  }

  String email() {
    return email;
  }

  Scaffold scaffold() {
    return scaffold;
  }

  int scaffoldVersion() {
    return scaffoldVersion;
  }

  Instant emailVerifiedAt() {
    return emailVerifiedAt;
  }

  String passwordHash() {
    return passwordHash;
  }
}
