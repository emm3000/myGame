package com.emm.mygame.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.util.MultiValueMap;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
class HonoRecordTest extends SharedPostgres {

  private static final JsonMapper JSON = new JsonMapper();
  private static final AtomicReference<Instant> SITTING_INSTANT = new AtomicReference<>();

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;

  HonoRecordTest(MockMvcTester mvc, JdbcClient jdbc) {
    this.mvc = mvc;
    this.jdbc = jdbc;
  }

  static Clock clock() {
    InstantSource sittingInstant = SITTING_INSTANT::get;
    return sittingInstant.withZone(ZoneOffset.UTC);
  }

  private record Request(String method, String path, Map<String, String> headers, String body) {}

  private record Answer(int status, List<String> setCookies, String body) {}

  private record Exchange(Request request, Answer answer) {}

  private record Sitting(String instant, List<String> seeds, List<Exchange> exchanges) {}

  static List<Sitting> sittings() throws IOException {
    try (InputStream record = new ClassPathResource("hono/record.json").getInputStream()) {
      return List.of(JSON.readValue(record, Sitting[].class));
    }
  }

  @ParameterizedTest
  @MethodSource("sittings")
  void java_answers_a_recorded_sitting_as_hono_did(Sitting sitting) throws Exception {
    SITTING_INSTANT.set(Instant.parse(sitting.instant()));
    jdbc.sql("truncate players cascade").update();
    sitting.seeds().forEach(seed -> jdbc.sql(seed).update());

    for (Exchange exchange : sitting.exchanges()) {
      assertAnswersAsHono(exchange);
    }
  }

  private void assertAnswersAsHono(Exchange exchange) throws Exception {
    Request request = exchange.request();
    Answer recorded = exchange.answer();
    MockHttpServletResponse answer = send(request);

    assertThat(answer.getStatus()).as("the status of %s", request).isEqualTo(recorded.status());
    assertThat(answer.getHeaders(HttpHeaders.SET_COOKIE))
        .as("each Set-Cookie of %s", request)
        .isEqualTo(recorded.setCookies());
    assertThat(JSON.readTree(answer.getContentAsByteArray()))
        .as("the body of %s", request)
        .isEqualTo(JSON.readTree(recorded.body()));
  }

  private MockHttpServletResponse send(Request request) {
    String body = Optional.ofNullable(request.body()).orElse("");
    return mvc.method(HttpMethod.valueOf(request.method()))
        .uri(request.path())
        .headers(HttpHeaders.copyOf(MultiValueMap.fromSingleValue(request.headers())))
        .content(body)
        .exchange()
        .getResponse();
  }
}
