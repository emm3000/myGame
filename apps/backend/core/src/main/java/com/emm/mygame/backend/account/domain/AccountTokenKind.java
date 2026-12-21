package com.emm.mygame.backend.account.domain;

import java.time.Duration;

public enum AccountTokenKind {
  RESET(Duration.ofHours(1)),
  VERIFY(Duration.ofHours(24));

  private final Duration lifetime;

  AccountTokenKind(Duration lifetime) {
    this.lifetime = lifetime;
  }

  Duration lifetime() {
    return lifetime;
  }

  boolean isRedeemableAgain() {
    return switch (this) {
      case RESET -> false;
      case VERIFY -> true;
    };
  }
}
