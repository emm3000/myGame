package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
class ChangeScaffoldControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Player ANA =
      new Player(AccountRows.ANA, "ana@example.com", Scaffold.ES, 0, null);

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final PlayerRepository players;

  ChangeScaffoldControllerTest(MockMvcTester mvc, JdbcClient jdbc, PlayerRepository players) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.players = players;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void sign_ana_in() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), NOW.plus(Duration.ofDays(1)));
  }

  @Test
  void a_change_answers_the_player_after_it() {
    assertThat(change("\"none\""))
        .hasStatus(200)
        .bodyJson()
        .isStrictlyEqualTo(
            """
            {"id":"00000000-0000-0000-0000-000000000001","email":"ana@example.com",
             "emailVerified":false,"scaffold":"none","scaffoldVersion":1,"chromePhase":"english"}
            """);
  }

  @ParameterizedTest
  @ValueSource(strings = {"\"NONE\"", "\" none \"", "\"fr\"", "\"1\"", "1", "null"})
  void a_refused_change_leaves_the_scaffold_and_its_version(String scaffold) {
    assertThat(change(scaffold)).hasStatus(400).hasBodyTextEqualTo("");

    assertThat(players.find(AccountRows.ANA)).get().usingRecursiveComparison().isEqualTo(ANA);
  }

  private MvcTestResult change(String scaffold) {
    return mvc.put()
        .uri("/player/scaffold")
        .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"scaffold\":" + scaffold + "}")
        .exchange();
  }
}
