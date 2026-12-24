package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class SignInControllerTest extends SharedPostgres {

  private static final String SPRING_WEB = "org.springframework.web";

  private final LoggingSystem logging;
  private final int port;

  SignInControllerTest(LoggingSystem logging, @LocalServerPort int port) {
    this.logging = logging;
    this.port = port;
  }

  @BeforeEach
  void write_springs_web_debug_lines() {
    logging.setLogLevel(SPRING_WEB, LogLevel.DEBUG);
  }

  @AfterEach
  void write_springs_web_lines_as_before() {
    logging.setLogLevel(SPRING_WEB, null);
  }

  @ParameterizedTest
  @ValueSource(strings = {"/auth/sign-in", "/auth/sign-in/native"})
  void refuses_an_address_of_a_hundred_thousand_dotted_letters(String path) throws Exception {
    HttpResponse<String> answer =
        signIn(
            path,
            """
            {"email":"%s@example.com","password":"piedra-y-oro"}\
            """
                .formatted("a.".repeat(100_000)));

    assertThat(answer.statusCode()).isEqualTo(401);
    assertThat(answer.body()).isEqualTo("{\"kind\":\"InvalidCredentials\"}");
  }

  @Test
  void refused_credentials_are_in_no_log_line(CapturedOutput output) throws Exception {
    HttpResponse<String> answer =
        signIn("/auth/sign-in", "{\"email\":\"ana@example.com\",\"password\":\"password-secret\"}");

    awaitSpringsLastLine(output);
    assertThat(answer.statusCode()).isEqualTo(401);
    assertThat(output).doesNotContain("ana@example.com", "password-secret");
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "\"password-secret\"",
        "{\"email\":\"email-secret\",\"password\":\"password-secret\"}",
        "{\"email\":\"email-secret@example.com\",\"password\":987654321}",
        "{\"email\":\"email-secret@example.com\",\"password\":passwordSecret}"
      })
  void a_refused_body_is_in_no_log_line(String body, CapturedOutput output) throws Exception {
    HttpResponse<String> answer = signIn("/auth/sign-in", body);

    awaitSpringsLastLine(output);
    assertThat(answer.statusCode()).isEqualTo(401);
    assertThat(answer.body()).isEqualTo("{\"kind\":\"InvalidCredentials\"}");
    assertThat(output)
        .doesNotContain("email-secret", "password-secret", "passwordSecret", "987654321");
  }

  private static void awaitSpringsLastLine(CapturedOutput output) {
    await()
        .atMost(Duration.ofSeconds(5))
        .until(() -> output.toString().contains("Completed 401 UNAUTHORIZED"));
  }

  private HttpResponse<String> signIn(String path, String body) throws Exception {
    return RealPort.send(
        RealPort.request(port, path).POST(HttpRequest.BodyPublishers.ofString(body)).build());
  }
}
