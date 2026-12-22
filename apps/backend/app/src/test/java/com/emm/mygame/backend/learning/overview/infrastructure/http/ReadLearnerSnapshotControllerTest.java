package com.emm.mygame.backend.learning.overview.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.Test;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class ReadLearnerSnapshotControllerTest extends SharedPostgres {

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();
  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");

  private final MockMvcTester mvc;
  private final CardRepository cards;
  private final JdbcClient jdbc;

  ReadLearnerSnapshotControllerTest(MockMvcTester mvc, CardRepository cards, JdbcClient jdbc) {
    this.mvc = mvc;
    this.cards = cards;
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

  @Test
  void reads_the_learner_with_one_statement_after_the_sessions() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(
        jdbc, TokenDigest.of("phone-session"), Instant.parse("2099-01-01T00:00:00Z"));
    cards.saveAll(
        AccountRows.ANA,
        List.of(
            new HeldCard("word-38", new EnteredCard(ENTERED_AT)),
            new HeldCard("word-48", new EnteredCard(ENTERED_AT))));
    STATEMENTS.clear();

    assertThat(mvc.get().uri("/learner").header(HttpHeaders.AUTHORIZATION, "Bearer phone-session"))
        .hasStatus(200);

    assertThat(STATEMENTS)
        .satisfiesExactly(
            session -> assertThat(session).contains("update sessions"),
            learner -> assertThat(learner).contains("from players player"));
  }
}
