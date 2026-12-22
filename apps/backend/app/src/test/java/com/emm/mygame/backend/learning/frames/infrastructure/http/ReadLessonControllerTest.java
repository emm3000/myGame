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
class ReadLessonControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");

  @TestBean private Clock clock;

  private final JdbcClient jdbc;
  private final int port;

  ReadLessonControllerTest(JdbcClient jdbc, @LocalServerPort int port) {
    this.jdbc = jdbc;
    this.port = port;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void sign_ana_in() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), NOW.plus(Duration.ofDays(1)));
  }

  @Test
  void a_percent_encoded_id_names_the_lesson_it_decodes_to() throws Exception {
    HttpResponse<String> encoded = read("/lessons/lesson%2D1");

    assertThat(encoded.statusCode()).isEqualTo(200);
    assertThat(encoded.body()).startsWith("{\"lessonId\":\"lesson-1\",");
  }

  @Test
  void a_lesson_the_curriculum_lacks_answers_404_with_no_body() throws Exception {
    HttpResponse<String> unknownLesson = read("/lessons/lesson-999");

    assertThat(unknownLesson.statusCode()).isEqualTo(404);
    assertThat(unknownLesson.body()).isEmpty();
    assertThat(unknownLesson.headers().firstValue(HttpHeaders.CONTENT_TYPE)).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/lessons/", "/lessons/lesson-1/", "/lessons/lesson-1/words"})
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
