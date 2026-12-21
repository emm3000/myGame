package com.emm.mygame.backend.account.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccountTokenTest {

  private static final Clock DAWN =
      Clock.fixed(Instant.parse("2026-12-20T08:00:00Z"), ZoneOffset.UTC);
  private static final Clock MINUTES_LATER = Clock.offset(DAWN, Duration.ofMinutes(5));

  @Test
  void a_verify_token_lives_24_hours() {
    assertThat(issuedAtDawn(AccountTokenKind.VERIFY).expiresAt())
        .isEqualTo(Instant.parse("2026-12-21T08:00:00Z"));
  }

  @Test
  void a_reset_token_lives_one_hour() {
    assertThat(issuedAtDawn(AccountTokenKind.RESET).expiresAt())
        .isEqualTo(Instant.parse("2026-12-20T09:00:00Z"));
  }

  @Test
  void a_reset_token_is_refused_the_second_time() {
    AccountToken resetToken = issuedAtDawn(AccountTokenKind.RESET);
    resetToken.redeem(AccountTokenKind.RESET, DAWN.instant());

    assertThatThrownBy(() -> resetToken.redeem(AccountTokenKind.RESET, MINUTES_LATER.instant()))
        .isInstanceOf(TokenInvalidException.class);
  }

  @Test
  void a_verify_token_redeemed_again_keeps_the_first_used_instant() {
    AccountToken verifyToken = issuedAtDawn(AccountTokenKind.VERIFY);
    verifyToken.redeem(AccountTokenKind.VERIFY, DAWN.instant());

    verifyToken.redeem(AccountTokenKind.VERIFY, MINUTES_LATER.instant());

    assertThat(verifyToken.usedAt()).contains(DAWN.instant());
  }

  private static AccountToken issuedAtDawn(AccountTokenKind kind) {
    return AccountToken.issuedAt(
        DAWN.instant(), TokenDigest.of("link-token"), new PlayerId(new UUID(0, 1)), kind);
  }
}
