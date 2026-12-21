package com.emm.mygame.backend;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.account.domain.PlayerIdGenerator;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLesson;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import com.emm.mygame.backend.platform.domain.InMemoryRandomSource;
import com.emm.mygame.backend.platform.domain.RandomSource;
import com.emm.mygame.backend.platform.infrastructure.concurrent.AfterResponse;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.io.IOException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "mygame.lessons=classpath:record-lessons/")
class HonoRecordTest extends SharedPostgres {

  private static final Duration SETTLES_WITHIN = Duration.ofSeconds(10);
  private static final JsonMapper JSON = new JsonMapper();
  private static final AtomicReference<Instant> SITTING_INSTANT = new AtomicReference<>();
  private static final AtomicInteger TOKENS_ISSUED = new AtomicInteger();
  private static final AtomicInteger IDS_ISSUED = new AtomicInteger();

  @TestBean private Clock clock;
  @TestBean private TokenGenerator tokens;
  @TestBean private PlayerIdGenerator ids;
  @TestBean private RandomSource random;

  private final JdbcClient jdbc;
  private final ChromeLessons chromeLessons;
  private final AfterResponse afterResponse;
  private final int port;

  HonoRecordTest(
      JdbcClient jdbc,
      ChromeLessons chromeLessons,
      AfterResponse afterResponse,
      @LocalServerPort int port) {
    this.jdbc = jdbc;
    this.chromeLessons = chromeLessons;
    this.afterResponse = afterResponse;
    this.port = port;
  }

  static Clock clock() {
    InstantSource sittingInstant = SITTING_INSTANT::get;
    return sittingInstant.withZone(ZoneOffset.UTC);
  }

  static TokenGenerator tokens() {
    return () -> new Token("record-token-" + TOKENS_ISSUED.incrementAndGet());
  }

  static PlayerIdGenerator ids() {
    return () ->
        new PlayerId(
            UUID.fromString(
                "00000000-0000-4000-8000-%012d".formatted(IDS_ISSUED.incrementAndGet())));
  }

  static RandomSource random() {
    return new InMemoryRandomSource();
  }

  private record Request(String method, String path, Map<String, String> headers, String body) {

    @Override
    public String toString() {
      return method + " " + path;
    }
  }

  private record Answer(int status, List<String> setCookies, String body) {}

  private record Exchange(Request request, Answer answer) {}

  private record Sitting(String instant, List<String> seeds, List<Exchange> exchanges) {}

  static List<Sitting> sittings() throws IOException {
    List<Sitting> sittings = new ArrayList<>();
    for (Resource record :
        new PathMatchingResourcePatternResolver().getResources("classpath:hono/*.json")) {
      sittings.addAll(List.of(JSON.readValue(record.getContentAsByteArray(), Sitting[].class)));
    }
    return List.copyOf(sittings);
  }

  @Test
  void the_replay_holds_the_chrome_lessons_of_the_content_hono_was_recorded_with() {
    assertThat(chromeLessons.lessons())
        .containsExactly(new ChromeLesson("lesson-1", List.of("lesson-1-1")));
  }

  @ParameterizedTest
  @MethodSource("sittings")
  void java_answers_a_recorded_sitting_as_hono_did(Sitting sitting) throws Exception {
    SITTING_INSTANT.set(Instant.parse(sitting.instant()));
    TOKENS_ISSUED.set(0);
    IDS_ISSUED.set(0);
    jdbc.sql("truncate players cascade").update();
    sitting.seeds().forEach(seed -> jdbc.sql(seed).update());

    for (Exchange exchange : sitting.exchanges()) {
      assertAnswersAsHono(exchange);
    }
  }

  private void assertAnswersAsHono(Exchange exchange) throws Exception {
    Request request = exchange.request();
    Answer recorded = exchange.answer();
    HttpResponse<String> answer = send(request);
    assertThat(afterResponse.settlesWithin(SETTLES_WITHIN)).as("the work of %s", request).isTrue();

    assertThat(answer.statusCode()).as("the status of %s", request).isEqualTo(recorded.status());
    assertThat(answer.headers().allValues(HttpHeaders.SET_COOKIE))
        .as("each Set-Cookie of %s", request)
        .isEqualTo(recorded.setCookies());
    assertThat(bodyOf(answer.body()))
        .as("the body of %s", request)
        .isEqualTo(bodyOf(recorded.body()));
  }

  private static Object bodyOf(String text) {
    try {
      return JSON.readTree(text);
    } catch (JacksonException notJson) {
      return text;
    }
  }

  private HttpResponse<String> send(Request request) throws Exception {
    String body = Optional.ofNullable(request.body()).orElse("");
    HttpRequest.Builder sent =
        RealPort.request(port, request.path())
            .method(request.method(), HttpRequest.BodyPublishers.ofString(body));
    request.headers().forEach(sent::header);
    return RealPort.send(sent.build());
  }
}
