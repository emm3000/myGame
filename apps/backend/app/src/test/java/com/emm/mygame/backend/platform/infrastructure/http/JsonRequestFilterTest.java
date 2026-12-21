package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class JsonRequestFilterTest extends SharedPostgres {

  private final int port;

  JsonRequestFilterTest(@LocalServerPort int port) {
    this.port = port;
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "text/plain",
        "application/x-www-form-urlencoded",
        "application/xml",
        "not a media type"
      })
  void a_body_is_read_as_json_whatever_its_content_type_says(String contentType) throws Exception {
    assertReachesTheRoute(unknownToken().header(HttpHeaders.CONTENT_TYPE, contentType).build());
  }

  @Test
  void a_body_without_a_content_type_is_read_as_json() throws Exception {
    assertReachesTheRoute(unknownToken().build());
  }

  private HttpRequest.Builder unknownToken() {
    return RealPort.request(port, "/auth/verify-email")
        .POST(HttpRequest.BodyPublishers.ofString("{\"token\":\"a-token-nobody-was-sent\"}"));
  }

  private static void assertReachesTheRoute(HttpRequest request) throws Exception {
    HttpResponse<String> answer = RealPort.send(request);

    assertThat(answer.statusCode()).isEqualTo(400);
    assertThat(answer.body()).isEqualTo("{\"kind\":\"TokenInvalid\"}");
  }
}
