package com.emm.mygame.backend.learning.frames.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "mygame.lessons=classpath:record-lessons/")
class ReadTextControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");

  @TestBean private Clock clock;

  private final JdbcClient jdbc;
  private final int port;

  ReadTextControllerTest(JdbcClient jdbc, @LocalServerPort int port) {
    this.jdbc = jdbc;
    this.port = port;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void sign_ana_in_with_the_first_lesson_studied() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), NOW.plus(Duration.ofDays(1)));
    jdbc.sql(
            """
            INSERT INTO cards (player_id, word_id, state, step, entered_at)
            SELECT id, 'lesson-1-1', 'learning', 0, now() FROM players
            """)
        .update();
  }

  @Test
  void a_percent_encoded_id_names_the_text_it_decodes_to() throws Exception {
    HttpResponse<String> encoded = read("/texts/text%2D1");

    assertThat(encoded.statusCode()).isEqualTo(200);
    assertThat(encoded.body()).startsWith("{\"id\":\"text-1\",");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/texts/text-999", "/texts/text-2"})
  void a_text_the_content_lacks_or_the_stage_has_not_reached_answers_the_same_empty_404(String path)
      throws Exception {
    HttpResponse<String> refused = read(path);

    assertThat(refused.statusCode()).isEqualTo(404);
    assertThat(refused.body()).isEmpty();
    assertThat(refused.headers().firstValue(HttpHeaders.CONTENT_TYPE)).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/texts", "/texts/", "/texts/text-1/", "/texts/text-1/sentences"})
  void a_path_around_the_route_answers_as_an_unknown_one(String path) throws Exception {
    HttpResponse<String> unknownPath = read(path);

    assertThat(unknownPath.statusCode()).isEqualTo(404);
    assertThat(unknownPath.body()).isEqualTo("404 Not Found");
  }

  private HttpResponse<String> read(String path) throws Exception {
    return RealPort.send(
        RealPort.request(port, path)
            .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
            .build());
  }
}
