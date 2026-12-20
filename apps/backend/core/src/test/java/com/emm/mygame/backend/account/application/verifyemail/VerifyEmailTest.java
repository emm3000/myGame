package com.emm.mygame.backend.account.application.verifyemail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryAccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenInvalidException;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VerifyEmailTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final String VERIFY_LINK = "verify-link-token";
  private static final String RESET_LINK = "reset-link-token";
  private static final Instant SIGNED_UP_AT = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant LINK_EXPIRES_AT = SIGNED_UP_AT.plus(Duration.ofDays(1));

  private final AccountTokenRepository accountTokens = new InMemoryAccountTokenRepository();
  private final PlayerRepository players = new InMemoryPlayerRepository();

  @BeforeEach
  void sign_ana_up() {
    players.save(new Player(ANA, Scaffold.ES));
    accountTokens.save(tokenOf(VERIFY_LINK, AccountTokenKind.VERIFY));
    accountTokens.save(tokenOf(RESET_LINK, AccountTokenKind.RESET));
  }

  @Test
  void verifies_the_email_the_link_was_sent_to() {
    verifyAt(SIGNED_UP_AT, VERIFY_LINK);

    assertThat(players.find(ANA).orElseThrow().emailVerifiedAt()).contains(SIGNED_UP_AT);
  }

  @Test
  void marks_the_token_used() {
    verifyAt(SIGNED_UP_AT, VERIFY_LINK);

    assertThat(accountTokens.find(TokenDigest.of(VERIFY_LINK)).orElseThrow().usedAt())
        .contains(SIGNED_UP_AT);
  }

  @Test
  void accepts_a_link_used_earlier_in_its_day() {
    verifyAt(SIGNED_UP_AT, VERIFY_LINK);

    assertThatCode(() -> verifyAt(LINK_EXPIRES_AT.minusMillis(1), VERIFY_LINK))
        .doesNotThrowAnyException();
  }

  @Test
  void keeps_the_first_verified_instant_when_a_link_is_used_again() {
    verifyAt(SIGNED_UP_AT, VERIFY_LINK);

    verifyAt(SIGNED_UP_AT.plus(Duration.ofHours(1)), VERIFY_LINK);

    assertThat(players.find(ANA).orElseThrow().emailVerifiedAt()).contains(SIGNED_UP_AT);
  }

  @Test
  void refuses_a_token_no_link_carried() {
    assertThatThrownBy(() -> verifyAt(SIGNED_UP_AT, "a-token-nobody-was-sent"))
        .isInstanceOf(TokenInvalidException.class);
  }

  @Test
  void refuses_a_link_at_its_expiry_instant() {
    assertThatThrownBy(() -> verifyAt(LINK_EXPIRES_AT, VERIFY_LINK))
        .isInstanceOf(TokenInvalidException.class);
  }

  @Test
  void refuses_a_reset_token() {
    assertThatThrownBy(() -> verifyAt(SIGNED_UP_AT, RESET_LINK))
        .isInstanceOf(TokenInvalidException.class);
  }

  private void verifyAt(Instant now, String token) {
    var verifyEmail = new VerifyEmail(accountTokens, players, Clock.fixed(now, ZoneOffset.UTC));
    verifyEmail.execute(new VerifyEmailCommand(token));
  }

  private static AccountToken tokenOf(String token, AccountTokenKind kind) {
    return new AccountToken(TokenDigest.of(token), ANA, kind, LINK_EXPIRES_AT);
  }
}
