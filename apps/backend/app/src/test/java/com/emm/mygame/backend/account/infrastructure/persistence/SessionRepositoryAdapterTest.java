package com.emm.mygame.backend.account.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.SessionRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class SessionRepositoryAdapterTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant TOMORROW = NOW.plus(Duration.ofDays(1));
  private static final Instant NEXT_WEEK = NOW.plus(Duration.ofDays(7));
  private static final TokenDigest PHONE = TokenDigest.of("phone-session");
  private static final TokenDigest LAPTOP = TokenDigest.of("laptop-session");

  private final SessionRepository sessions;
  private final JdbcClient jdbc;

  SessionRepositoryAdapterTest(SessionRepository sessions, JdbcClient jdbc) {
    this.sessions = sessions;
    this.jdbc = jdbc;
  }

  @BeforeEach
  void sign_ana_in_twice() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA, "es");
    AccountRows.openSession(jdbc, PHONE, TOMORROW);
    AccountRows.openSession(jdbc, LAPTOP, TOMORROW);
  }

  @Test
  void a_renewal_answers_the_player_of_the_session() {
    assertThat(sessions.renew(PHONE, NOW, NEXT_WEEK)).contains(AccountRows.ANA);
  }

  @Test
  void a_renewal_moves_the_expiry_of_no_other_session() {
    sessions.renew(PHONE, NOW, NEXT_WEEK);

    assertThat(AccountRows.sessionExpiry(jdbc, LAPTOP)).contains(TOMORROW);
  }

  @Test
  void closing_a_session_leaves_the_players_other_one_open() {
    sessions.close(PHONE);

    assertThat(AccountRows.sessionExpiry(jdbc, PHONE)).isEmpty();
    assertThat(AccountRows.sessionExpiry(jdbc, LAPTOP)).contains(TOMORROW);
  }
}
