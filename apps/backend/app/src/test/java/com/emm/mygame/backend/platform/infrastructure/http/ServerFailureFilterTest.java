package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({FailingController.class, FailingFilter.class})
@ExtendWith(OutputCaptureExtension.class)
class ServerFailureFilterTest extends SharedPostgres {

  private final int port;

  ServerFailureFilterTest(@LocalServerPort int port) {
    this.port = port;
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/fails",
        "/fails-with-an-error",
        "/fails-in-a-query",
        "/fails-in-writing",
        FailingFilter.THROWS,
        FailingFilter.THROWS_AN_ERROR
      })
  void a_failure_answers_500_with_no_body(String path) throws Exception {
    HttpResponse<String> answer = RealPort.send(RealPort.request(port, path).build());

    assertThat(answer.statusCode()).isEqualTo(500);
    assertThat(answer.body()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({
    "/fails, IllegalStateException",
    "/fails-with-an-error, NoClassDefFoundError",
    "/fails-in-a-query, DataException 22P02",
    "/fails-in-writing, HttpMessageNotWritableException",
    FailingFilter.THROWS + ", IllegalStateException",
    FailingFilter.THROWS_AN_ERROR + ", NoClassDefFoundError"
  })
  void a_failure_writes_one_line_naming_its_class(String path, String cause, CapturedOutput output)
      throws Exception {
    RealPort.send(RealPort.request(port, path).build());

    assertThat(failureLines(output))
        .singleElement()
        .asString()
        .endsWith(" : GET " + path + " 500 " + cause);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/fails",
        "/fails-with-an-error",
        "/fails-in-a-query",
        "/fails-in-writing",
        FailingFilter.THROWS,
        FailingFilter.THROWS_AN_ERROR
      })
  void a_failure_never_writes_its_message(String path, CapturedOutput output) throws Exception {
    RealPort.send(RealPort.request(port, path).build());

    assertThat(output).doesNotContain("ana@example.com");
  }

  @ParameterizedTest
  @ValueSource(strings = {"/health", "/nowhere", "/error"})
  void an_answer_under_500_writes_no_line(String path, CapturedOutput output) throws Exception {
    RealPort.send(RealPort.request(port, path).build());

    assertThat(failureLines(output)).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"/fails", FailingFilter.THROWS})
  void a_failure_writes_nothing_private_the_request_carried(String path, CapturedOutput output)
      throws Exception {
    HttpRequest carryingSecrets =
        RealPort.request(port, path + "?token=query-secret")
            .header(HttpHeaders.COOKIE, "session=cookie-secret")
            .header(HttpHeaders.AUTHORIZATION, "Bearer bearer-secret")
            .POST(HttpRequest.BodyPublishers.ofString("body-secret"))
            .build();

    RealPort.send(carryingSecrets);

    assertThat(failureLines(output)).singleElement().asString().contains("POST " + path + " 500");
    assertThat(output)
        .doesNotContain("query-secret", "cookie-secret", "bearer-secret", "body-secret");
  }

  @Test
  void a_malformed_body_writes_nothing_it_held(CapturedOutput output) throws Exception {
    HttpRequest unknownField =
        RealPort.request(port, "/auth/verify-email")
            .POST(HttpRequest.BodyPublishers.ofString("{\"token\":\"\",\"body-secret\":1}"))
            .build();

    HttpResponse<String> answer = RealPort.send(unknownField);

    assertThat(answer.statusCode()).isEqualTo(400);
    assertThat(failureLines(output)).isEmpty();
    assertThat(output).doesNotContain("body-secret");
  }

  @Test
  void a_malformed_cookie_header_writes_nothing_it_held(CapturedOutput output) throws Exception {
    HttpRequest malformedCookie =
        RealPort.request(port, "/health")
            .header(HttpHeaders.COOKIE, "session=cookie-secret junk")
            .build();

    HttpResponse<String> answer = RealPort.send(malformedCookie);

    assertThat(answer.statusCode()).isEqualTo(200);
    assertThat(output).doesNotContain("cookie-secret");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "Cookie : session=cookie-secret",
        "Authorization : Bearer bearer-secret",
        "Authorization: Bearer bearer-secret\u0001"
      })
  void a_header_that_breaks_rfc_9112_writes_nothing_it_held(
      String headerLine, CapturedOutput output) throws Exception {
    String statusLine = RealPort.readStatusLine(port, headerLine);

    assertThat(statusLine).startsWith("HTTP/1.1 400");
    assertThat(output).doesNotContain("cookie-secret", "bearer-secret");
  }

  private static List<String> failureLines(CapturedOutput output) {
    return output.getAll().lines().filter(line -> line.contains(" ERROR ")).toList();
  }
}
