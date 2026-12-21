package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccountTokenTest {

  @Test
  void keeps_the_first_used_instant_when_redeemed_again() {
    Instant firstUse = Instant.parse("2026-12-20T08:00:00Z");
    var verifyToken =
        new AccountToken(
            TokenDigest.of("verify-link-token"),
            new PlayerId(new UUID(0, 1)),
            AccountTokenKind.VERIFY,
            firstUse.plus(Duration.ofDays(1)),
            null);
    verifyToken.redeem(AccountTokenKind.VERIFY, firstUse);

    verifyToken.redeem(AccountTokenKind.VERIFY, firstUse.plus(Duration.ofHours(1)));

    assertThat(verifyToken.usedAt()).contains(firstUse);
  }
}
