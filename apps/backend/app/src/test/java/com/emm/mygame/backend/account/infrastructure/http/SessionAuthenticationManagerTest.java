package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.SessionRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;

@SpringBootTest
class SessionAuthenticationManagerTest extends SharedPostgres {

  private static final TokenDigest PHONE = TokenDigest.of("phone-session");
  private static final Instant EXPIRES_AT = Instant.parse("2026-12-20T08:00:00Z");

  private final SessionRepository sessions;
  private final JdbcClient jdbc;

  SessionAuthenticationManagerTest(SessionRepository sessions, JdbcClient jdbc) {
    this.sessions = sessions;
    this.jdbc = jdbc;
  }

  @BeforeEach
  void sign_ana_in() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA, "es");
    AccountRows.openSession(jdbc, PHONE, EXPIRES_AT);
  }

  @Test
  void refuses_a_session_at_its_expiry_instant() {
    assertThatThrownBy(() -> authenticateAt(EXPIRES_AT))
        .isInstanceOf(BadCredentialsException.class);
  }

  @Test
  void renews_a_live_session_to_30_days_from_now() {
    authenticateAt(EXPIRES_AT.minusMillis(1));

    assertThat(AccountRows.sessionExpiry(jdbc, PHONE))
        .contains(Instant.parse("2027-01-19T07:59:59.999Z"));
  }

  private void authenticateAt(Instant now) {
    new SessionAuthenticationManager(sessions, Clock.fixed(now, ZoneOffset.UTC))
        .authenticate(new PreAuthenticatedAuthenticationToken(PHONE, null));
  }
}
