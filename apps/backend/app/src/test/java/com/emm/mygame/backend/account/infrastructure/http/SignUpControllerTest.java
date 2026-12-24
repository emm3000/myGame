package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class SignUpControllerTest extends SharedPostgres {

  private static final String SPRING_WEB = "org.springframework.web";

  @TestBean private TokenGenerator tokens;

  private final int port;
  private final JdbcClient jdbc;
  private final LoggingSystem logging;

  SignUpControllerTest(@LocalServerPort int port, JdbcClient jdbc, LoggingSystem logging) {
    this.port = port;
    this.jdbc = jdbc;
    this.logging = logging;
  }

  static TokenGenerator tokens() {
    return () -> new Token("token-secret");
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
  void clear_the_accounts() {
    AccountRows.clear(jdbc);
  }

  @ParameterizedTest
  @CsvSource(
      quoteCharacter = '`',
      textBlock =
          """
          201, /auth/sign-up, `{"email":"secret@example.com","password":"password-secret","scaffold":"es"}`
          201, /auth/sign-up/native, `{"email":"secret@example.com","password":"password-secret","scaffold":"es"}`
          400, /auth/sign-up, `{"email":"email-secret","password":"password-secret","scaffold":"es"}`
          400, /auth/sign-up, `{"email":"secret@example.com","password":"secret7","scaffold":"es"}`
          400, /auth/sign-up, `{"email":"secret@example.com","password":"password-secret","scaffold":"fr"}`
          400, /auth/sign-up, `{"email":"secret@example.com","password":password-secret}`
          """)
  void a_sign_up_writes_nothing_it_was_sent(
      int status, String route, String body, CapturedOutput output) throws Exception {
    assertThat(signUp(route, body).statusCode()).isEqualTo(status);

    assertThat(output).doesNotContain("secret", "verify-email");
  }

  @Test
  void a_refused_help_language_is_in_no_log_line(CapturedOutput output) throws Exception {
    HttpResponse<String> answer =
        signUp(
            "/auth/sign-up",
            """
            {"email":"ana@example.com","password":"piedra-y-oro","scaffold":"private-language"}\
            """);

    await()
        .atMost(Duration.ofSeconds(5))
        .until(() -> output.toString().contains("Completed 400 BAD_REQUEST"));
    assertThat(answer.statusCode()).isEqualTo(400);
    assertThat(output)
        .contains("Read \"application/json", "SignUpRequest[")
        .doesNotContain("private-language");
  }

  private HttpResponse<String> signUp(String route, String body) throws Exception {
    return RealPort.send(
        RealPort.request(port, route).POST(HttpRequest.BodyPublishers.ofString(body)).build());
  }
}
