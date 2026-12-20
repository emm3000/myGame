package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.AccountTokenKind;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;

@Entity
@Table(name = "account_tokens")
class AccountTokenEntity {

  @Id private String tokenDigest;
  private UUID playerId;

  @Convert(converter = AccountTokenKindConverter.class)
  @ColumnTransformer(write = "?::account_token_kind")
  private AccountTokenKind kind;

  private Instant expiresAt;
  private Instant usedAt;

  protected AccountTokenEntity() {}

  AccountTokenEntity(
      String tokenDigest, UUID playerId, AccountTokenKind kind, Instant expiresAt, Instant usedAt) {
    this.tokenDigest = tokenDigest;
    this.playerId = playerId;
    this.kind = kind;
    this.expiresAt = expiresAt;
    this.usedAt = usedAt;
  }

  String tokenDigest() {
    return tokenDigest;
  }

  UUID playerId() {
    return playerId;
  }

  AccountTokenKind kind() {
    return kind;
  }

  Instant expiresAt() {
    return expiresAt;
  }

  Instant usedAt() {
    return usedAt;
  }
}
