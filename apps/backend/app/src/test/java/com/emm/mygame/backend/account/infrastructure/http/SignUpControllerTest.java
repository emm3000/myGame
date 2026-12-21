package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.Token;
import com.emm.mygame.backend.account.domain.TokenGenerator;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class SignUpControllerTest extends SharedPostgres {

  @TestBean private TokenGenerator tokens;

  private final int port;
  private final JdbcClient jdbc;

  SignUpControllerTest(@LocalServerPort int port, JdbcClient jdbc) {
    this.port = port;
    this.jdbc = jdbc;
  }

  static TokenGenerator tokens() {
    return () -> new Token("token-secret");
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
          201, `{"email":"secret@example.com","password":"password-secret","scaffold":"es"}`
          400, `{"email":"email-secret","password":"password-secret","scaffold":"es"}`
          400, `{"email":"secret@example.com","password":"secret7","scaffold":"es"}`
          400, `{"email":"secret@example.com","password":"password-secret","scaffold":"fr"}`
          400, `{"email":"secret@example.com","password":password-secret}`
          """)
  void a_sign_up_writes_nothing_it_was_sent(int status, String body, CapturedOutput output)
      throws Exception {
    assertThat(signUp(body).statusCode()).isEqualTo(status);

    assertThat(output).doesNotContain("secret");
  }

  @Test
  void a_mail_that_is_not_sent_is_logged_without_its_link_or_its_reader(CapturedOutput output)
      throws Exception {
    signUp(
        "{\"email\":\"secret@example.com\",\"password\":\"password-secret\",\"scaffold\":\"es\"}");

    assertThat(output).contains("a mail was not sent: ").doesNotContain("secret", "verify-email");
  }

  private HttpResponse<String> signUp(String body) throws Exception {
    return RealPort.send(
        RealPort.request(port, "/auth/sign-up")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build());
  }
}
