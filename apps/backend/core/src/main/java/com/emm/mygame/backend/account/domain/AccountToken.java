package com.emm.mygame.backend.account.domain;

import java.time.Instant;
import java.util.Optional;

public class AccountToken {

  private final TokenDigest digest;
  private final PlayerId playerId;
  private final AccountTokenKind kind;
  private final Instant expiresAt;
  private Instant usedAt;

  public AccountToken(
      TokenDigest digest, PlayerId playerId, AccountTokenKind kind, Instant expiresAt) {
    this(digest, playerId, kind, expiresAt, null);
  }

  public AccountToken(
      TokenDigest digest,
      PlayerId playerId,
      AccountTokenKind kind,
      Instant expiresAt,
      Instant usedAt) {
    this.digest = digest;
    this.playerId = playerId;
    this.kind = kind;
    this.expiresAt = expiresAt;
    this.usedAt = usedAt;
  }

  public void redeem(AccountTokenKind asked, Instant now) {
    if (kind != asked || !now.isBefore(expiresAt)) {
      throw new TokenInvalidException();
    }
    if (usedAt == null) {
      usedAt = now;
    }
  }

  public TokenDigest digest() {
    return digest;
  }

  public PlayerId playerId() {
    return playerId;
  }

  public AccountTokenKind kind() {
    return kind;
  }

  public Instant expiresAt() {
    return expiresAt;
  }

  public Optional<Instant> usedAt() {
    return Optional.ofNullable(usedAt);
  }
}
