package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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
  @ValueSource(strings = {"application/x-www-form-urlencoded", "not a media type"})
  void a_body_is_read_as_json_whatever_its_content_type_says(String contentType) throws Exception {
    HttpRequest unknownToken =
        RealPort.request(port, "/auth/verify-email")
            .header(HttpHeaders.CONTENT_TYPE, contentType)
            .POST(HttpRequest.BodyPublishers.ofString("{\"token\":\"a-token-nobody-was-sent\"}"))
            .build();

    HttpResponse<String> answer = RealPort.send(unknownToken);

    assertThat(answer.statusCode()).isEqualTo(400);
    assertThat(answer.body()).isEqualTo("{\"kind\":\"TokenInvalid\"}");
  }
}
