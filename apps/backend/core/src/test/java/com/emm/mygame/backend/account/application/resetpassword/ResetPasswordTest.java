package com.emm.mygame.backend.account.application.resetpassword;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.AccountToken;
import com.emm.mygame.backend.account.domain.AccountTokenKind;
import com.emm.mygame.backend.account.domain.AccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryAccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryPasswordHasher;
import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.InMemorySessionRepository;
import com.emm.mygame.backend.account.domain.NewPassword;
import com.emm.mygame.backend.account.domain.PasswordHasher;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.account.domain.SessionRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.account.domain.TokenInvalidException;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ResetPasswordTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final String RESET_LINK = "reset-link-token";
  private static final String NEW_PASSWORD = "acero-y-trigo";
  private static final TokenDigest PHONE = TokenDigest.of("phone-session");
  private static final Instant ASKED_AT = Instant.parse("2026-12-20T08:00:00Z");

  private final PasswordHasher passwords = new InMemoryPasswordHasher();
  private final AccountTokenRepository accountTokens = new InMemoryAccountTokenRepository();
  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final SessionRepository sessions = new InMemorySessionRepository();

  @BeforeEach
  void send_ana_a_reset_link() {
    players.register(new Player(ANA, "ana@example.com", Scaffold.ES, 0, null));
    accountTokens.save(
        AccountToken.issuedAt(ASKED_AT, TokenDigest.of(RESET_LINK), ANA, AccountTokenKind.RESET));
  }

  @Test
  void stores_a_hash_of_the_new_password() {
    resetAt(ASKED_AT, RESET_LINK);

    assertThat(passwords.matches(players.findPasswordHash(ANA), NEW_PASSWORD)).isTrue();
  }

  @Test
  void closes_the_players_sessions() {
    sessions.open(new Session(PHONE, ANA, ASKED_AT.plus(Session.LIFETIME)));

    resetAt(ASKED_AT, RESET_LINK);

    assertThat(sessions.renew(PHONE, ASKED_AT, ASKED_AT.plus(Session.LIFETIME))).isEmpty();
  }

  @Test
  void refuses_a_link_used_before() {
    resetAt(ASKED_AT, RESET_LINK);

    assertThatThrownBy(() -> resetAt(ASKED_AT.plusSeconds(1), RESET_LINK))
        .isInstanceOf(TokenInvalidException.class);
  }

  @Test
  void refuses_a_token_no_link_carried() {
    assertThatThrownBy(() -> resetAt(ASKED_AT, "a-token-nobody-was-sent"))
        .isInstanceOf(TokenInvalidException.class);
  }

  private void resetAt(Instant now, String token) {
    var resetPassword =
        new ResetPassword(
            passwords, accountTokens, players, sessions, Clock.fixed(now, ZoneOffset.UTC));
    resetPassword.execute(new ResetPasswordCommand(token, NewPassword.of(NEW_PASSWORD)));
  }
}
