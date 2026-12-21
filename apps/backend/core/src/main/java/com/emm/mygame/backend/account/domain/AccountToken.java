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

  public static AccountToken issuedAt(
      Instant now, TokenDigest digest, PlayerId playerId, AccountTokenKind kind) {
    return new AccountToken(digest, playerId, kind, now.plus(kind.lifetime()), null);
  }

  public void redeem(AccountTokenKind asked, Instant now) {
    if (kind != asked || isExpiredAt(now) || isSpent()) {
      throw new TokenInvalidException();
    }
    if (usedAt == null) {
      usedAt = now;
    }
  }

  public boolean isReplacedBy(AccountToken issued, Instant now) {
    return playerId.equals(issued.playerId)
        && (kind == issued.kind || usedAt != null || isExpiredAt(now));
  }

  private boolean isExpiredAt(Instant now) {
    return !now.isBefore(expiresAt);
  }

  private boolean isSpent() {
    return usedAt != null && !kind.isRedeemableAgain();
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
