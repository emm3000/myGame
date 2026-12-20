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
  @CsvSource({
    "/fails, IllegalStateException",
    "/fails-with-an-error, NoClassDefFoundError",
    "/fails-in-a-query, DataIntegrityViolationException 23514",
    FailingFilter.THROWS + ", IllegalStateException",
    FailingFilter.THROWS_AN_ERROR + ", NoClassDefFoundError"
  })
  void a_failure_answers_an_empty_500_and_writes_one_line_naming_its_class(
      String path, String cause, CapturedOutput output) throws Exception {
    HttpResponse<String> answer = RealPort.send(RealPort.request(port, path).build());

    assertThat(answer.statusCode()).isEqualTo(500);
    assertThat(answer.body()).isEmpty();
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
        FailingFilter.THROWS,
        FailingFilter.THROWS_AN_ERROR,
        FailingFilter.SENDS_503
      })
  void a_failure_never_writes_its_message(String path, CapturedOutput output) throws Exception {
    RealPort.send(RealPort.request(port, path).build());

    assertThat(output).doesNotContain("ana@example.com");
  }

  @Test
  void a_failure_sent_with_no_exception_writes_one_line_with_its_status(CapturedOutput output)
      throws Exception {
    RealPort.send(RealPort.request(port, FailingFilter.SENDS_503).build());

    assertThat(failureLines(output))
        .singleElement()
        .asString()
        .endsWith(" : GET " + FailingFilter.SENDS_503 + " 503");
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

  private static List<String> failureLines(CapturedOutput output) {
    return output.getAll().lines().filter(line -> line.contains(" ERROR ")).toList();
  }
}
