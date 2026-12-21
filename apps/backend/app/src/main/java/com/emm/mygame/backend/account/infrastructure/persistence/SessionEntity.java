package com.emm.mygame.backend.account.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sessions")
class SessionEntity {

  @Id private String tokenDigest;
  private UUID playerId;
  private Instant expiresAt;

  protected SessionEntity() {}
}
