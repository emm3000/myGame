package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class ChangeScaffoldControllerTest extends SharedPostgres {

  private static final String SPRING_WEB = "org.springframework.web";
  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Player ANA =
      new Player(AccountRows.ANA, "ana@example.com", Scaffold.ES, 0, null);

  @TestBean private Clock clock;

  private final JdbcClient jdbc;
  private final PlayerRepository players;
  private final LoggingSystem logging;
  private final int port;

  ChangeScaffoldControllerTest(
      JdbcClient jdbc, PlayerRepository players, LoggingSystem logging, @LocalServerPort int port) {
    this.jdbc = jdbc;
    this.players = players;
    this.logging = logging;
    this.port = port;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void write_springs_web_debug_lines() {
    logging.setLogLevel(SPRING_WEB, LogLevel.DEBUG);
  }

  @AfterEach
  void write_springs_web_lines_as_before() {
    logging.setLogLevel(SPRING_WEB, null);
  }

  @BeforeEach
  void sign_ana_in() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), NOW.plus(Duration.ofDays(1)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"\"NONE\"", "\" none \"", "\"fr\"", "\"1\"", "1", "null"})
  void a_refused_change_leaves_the_scaffold_and_its_version(String scaffold) throws Exception {
    HttpResponse<String> answer = change(scaffold);

    assertThat(answer.statusCode()).isEqualTo(400);
    assertThat(answer.body()).isEmpty();

    assertThat(players.find(AccountRows.ANA)).get().usingRecursiveComparison().isEqualTo(ANA);
  }

  @Test
  void a_refused_help_language_is_in_no_log_line(CapturedOutput output) throws Exception {
    HttpResponse<String> answer = change("\"private-language\"");

    await()
        .atMost(Duration.ofSeconds(5))
        .until(() -> output.toString().contains("Completed 400 BAD_REQUEST"));
    assertThat(answer.statusCode()).isEqualTo(400);
    assertThat(output)
        .contains("Read \"application/json", "ChangeScaffoldRequest[")
        .doesNotContain("private-language");
  }

  private HttpResponse<String> change(String scaffold) throws Exception {
    return RealPort.send(
        RealPort.request(port, "/player/scaffold")
            .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
            .PUT(HttpRequest.BodyPublishers.ofString("{\"scaffold\":" + scaffold + "}"))
            .build());
  }
}
