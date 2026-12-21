package com.emm.mygame.backend.account.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.account.domain.SessionRepository;
import com.emm.mygame.backend.account.domain.SessionRepositoryContractTest;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class SessionRepositoryAdapterTest extends SharedPostgres {

  private static final Instant EXPIRY = Instant.parse("2026-12-21T08:00:00Z");
  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();

  private final SessionRepository sessions;
  private final JdbcClient jdbc;

  SessionRepositoryAdapterTest(SessionRepository sessions, JdbcClient jdbc) {
    this.sessions = sessions;
    this.jdbc = jdbc;
  }

  @TestConfiguration
  static class RecordedStatements {

    @Bean
    HibernatePropertiesCustomizer recordStatements() {
      StatementInspector inspector =
          sql -> {
            STATEMENTS.add(sql);
            return sql;
          };
      return properties -> properties.put(JdbcSettings.STATEMENT_INSPECTOR, inspector);
    }
  }

  @BeforeEach
  void clear_the_accounts() {
    AccountRows.clear(jdbc);
  }

  @Test
  void opens_a_session_with_one_insert_and_no_select() {
    AccountRows.register(jdbc, AccountRows.ANA, "es");
    STATEMENTS.clear();

    sessions.open(new Session(TokenDigest.of("phone-session"), AccountRows.ANA, EXPIRY));

    assertThat(STATEMENTS)
        .singleElement()
        .asString()
        .startsWithIgnoringCase("insert into sessions");
  }

  @Test
  void stores_the_digest_and_never_the_token() {
    AccountRows.register(jdbc, AccountRows.ANA, "es");

    sessions.open(new Session(TokenDigest.of("phone-session"), AccountRows.ANA, EXPIRY));

    assertThat(jdbc.sql("select sessions::text from sessions").query(String.class).single())
        .contains("7f96289052a1729f41b97d8633b67d4b21b339d7fab08a92370a6c3703ef1647")
        .doesNotContain("phone-session");
  }

  @Nested
  class OnPostgres extends SessionRepositoryContractTest {

    @Override
    protected SessionRepository sessions() {
      return sessions;
    }

    @Override
    protected void register(PlayerId id) {
      AccountRows.register(jdbc, id, "es");
    }
  }
}
