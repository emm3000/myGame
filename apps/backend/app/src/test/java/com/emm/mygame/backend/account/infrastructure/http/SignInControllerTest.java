package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.platform.infrastructure.http.RealPort;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ExtendWith(OutputCaptureExtension.class)
class SignInControllerTest extends SharedPostgres {

  private final int port;

  SignInControllerTest(@LocalServerPort int port) {
    this.port = port;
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

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"email\":\"ana@example.com\",\"password\":\"password-secret\"}",
        "{\"email\":\"email-secret\",\"password\":\"password-secret\"}",
        "{\"email\":\"email-secret@example.com\",\"password\":987654321}",
        "{\"email\":\"email-secret@example.com\",\"password\":password-secret}"
      })
  void a_refused_sign_in_writes_nothing_it_was_sent(String body, CapturedOutput output)
      throws Exception {
    HttpResponse<String> answer = signIn("/auth/sign-in", body);

    assertThat(answer.statusCode()).isEqualTo(401);
    assertThat(output)
        .doesNotContain("ana@example.com", "email-secret", "password-secret", "987654321");
  }

  private HttpResponse<String> signIn(String path, String body) throws Exception {
    return RealPort.send(
        RealPort.request(port, path).POST(HttpRequest.BodyPublishers.ofString(body)).build());
  }
}
