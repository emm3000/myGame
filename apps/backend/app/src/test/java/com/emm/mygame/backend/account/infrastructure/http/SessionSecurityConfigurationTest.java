package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.RecordedStatements;
import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(RecordedStatements.Recorder.class)
class SessionSecurityConfigurationTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant TOMORROW = NOW.plus(Duration.ofDays(1));
  private static final TokenDigest PHONE = TokenDigest.of("phone-session");

  @TestBean private Clock clock;

  private final JdbcClient jdbc;
  private final RecordedStatements statements;
  private final int port;

  SessionSecurityConfigurationTest(
      JdbcClient jdbc, RecordedStatements statements, @LocalServerPort int port) {
    this.jdbc = jdbc;
    this.statements = statements;
    this.port = port;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void sign_ana_in() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, PHONE, TOMORROW);
  }

  @ParameterizedTest
  @CsvSource({
    "GET, /health",
    "POST, /auth/verify-email",
    "GET, /no-such-path",
    "GET, /auth/sign-out"
  })
  void a_route_that_asks_for_no_session_renews_none(String method, String path) throws Exception {
    send(method, path);

    assertThat(AccountRows.sessionExpiry(jdbc, PHONE)).contains(TOMORROW);
  }

  @Test
  void a_signed_in_request_renews_its_session_with_one_update() throws Exception {
    statements.clear();

    HttpResponse<String> signedOut = send("POST", "/auth/sign-out");

    assertThat(signedOut.statusCode()).isEqualTo(204);
    assertThat(statements.sent())
        .satisfiesExactly(
            renewal -> assertThat(renewal).startsWith("update sessions set expires_at"),
            closing -> assertThat(closing).startsWith("delete from sessions"));
  }

  @Test
  void reading_the_session_asks_for_the_renewal_the_player_and_the_progress() throws Exception {
    statements.clear();

    HttpResponse<String> read = send("GET", "/auth/session");

    assertThat(read.statusCode()).isEqualTo(200);
    assertThat(statements.sent())
        .satisfiesExactly(
            renewal -> assertThat(renewal).startsWith("update sessions set expires_at"),
            player -> assertThat(player).contains("from players"),
            progress -> assertThat(progress).contains("from cards", "from retained_lessons"));
  }

  @Test
  void changing_the_scaffold_reads_no_player_before_or_after_its_one_update() throws Exception {
    statements.clear();

    HttpResponse<String> changed =
        send(
            "PUT",
            "/player/scaffold",
            HttpRequest.BodyPublishers.ofString("{\"scaffold\":\"none\"}"));

    assertThat(changed.statusCode()).isEqualTo(200);
    assertThat(statements.sent())
        .satisfiesExactly(
            renewal -> assertThat(renewal).startsWith("update sessions set expires_at"),
            change -> assertThat(change).startsWith("update players").contains("returning"),
            progress -> assertThat(progress).contains("from cards", "from retained_lessons"));
  }

  private HttpResponse<String> send(String method, String path) throws Exception {
    return send(method, path, HttpRequest.BodyPublishers.noBody());
  }

  private HttpResponse<String> send(String method, String path, HttpRequest.BodyPublisher body)
      throws Exception {
    return RealPort.send(
        RealPort.request(port, path)
            .method(method, body)
            .header(HttpHeaders.COOKIE, "session=phone-session")
            .build());
  }
}
