package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import jakarta.servlet.RequestDispatcher;
import java.net.http.HttpRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class ServletErrorControllerTest extends SharedPostgres {

  private final MockMvcTester mvc;
  private final int port;

  ServletErrorControllerTest(MockMvcTester mvc, @LocalServerPort int port) {
    this.mvc = mvc;
    this.port = port;
  }

  @Test
  void a_server_failure_the_container_forwards_answers_500_with_no_body() {
    assertThat(mvc.get().uri("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500))
        .hasStatus(500)
        .hasBodyTextEqualTo("")
        .headers()
        .doesNotContainHeader(HttpHeaders.CONTENT_TYPE);
  }

  @Test
  void trace_which_tomcat_refuses_answers_as_an_unknown_path() throws Exception {
    HttpRequest trace =
        RealPort.request(port, "/health")
            .method("TRACE", HttpRequest.BodyPublishers.noBody())
            .build();

    RealPort.assertAnswersNotFound(RealPort.send(trace));
  }

  @Test
  void the_error_page_asked_directly_answers_as_an_unknown_path() throws Exception {
    RealPort.assertAnswersNotFound(RealPort.send(RealPort.request(port, "/error").build()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"zz", "3"})
  void a_body_whose_chunk_size_is_wrong_answers_400_with_no_body(String chunkSize)
      throws Exception {
    String brokenChunk =
        String.join(
            "\r\n",
            "POST /auth/verify-email HTTP/1.1",
            "Host: " + RealPort.ADDRESS,
            "Content-Type: application/json",
            "Connection: close",
            "Transfer-Encoding: chunked",
            "",
            chunkSize,
            "{\"token\":\"x\"}",
            "0",
            "",
            "");

    String answer = RealPort.readWholeAnswer(port, brokenChunk);

    assertThat(answer)
        .startsWith("HTTP/1.1 400")
        .contains("\r\n\r\n")
        .doesNotContainIgnoringCase(HttpHeaders.TRANSFER_ENCODING);
    assertThat(answer.split("\r\n\r\n", 2)[1]).isEmpty();
  }
}
