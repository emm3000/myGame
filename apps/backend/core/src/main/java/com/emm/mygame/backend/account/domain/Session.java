package com.emm.mygame.backend.account.domain;

import java.time.Duration;
import java.time.Instant;

public record Session(TokenDigest digest, PlayerId playerId, Instant expiresAt) {

  public static final Duration LIFETIME = Duration.ofDays(30);
}
