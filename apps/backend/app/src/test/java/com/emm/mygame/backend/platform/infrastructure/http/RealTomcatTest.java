package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(FailingController.class)
class RealTomcatTest {

  private static final MediaType PLAIN_TEXT = MediaType.parseMediaType("text/plain; charset=UTF-8");

  private final int port;

  RealTomcatTest(@LocalServerPort int port) {
    this.port = port;
  }

  @Test
  void get_health_answers_200_application_json_status_ok() throws Exception {
    HttpResponse<String> answer = send("GET", "/health");

    assertThat(answer.statusCode()).isEqualTo(200);
    assertThat(contentTypeOf(answer)).isEqualTo(MediaType.APPLICATION_JSON);
    assertThat(answer.body()).isEqualTo("{\"status\":\"ok\"}");
  }

  @Test
  void an_unknown_path_answers_404_text_plain_404_not_found() throws Exception {
    assertNotFound(send("GET", "/nowhere"));
  }

  @Test
  void a_known_path_asked_with_another_method_answers_as_an_unknown_one() throws Exception {
    assertNotFound(send("POST", "/health"));
  }

  @Test
  void options_on_a_known_path_answers_as_an_unknown_one() throws Exception {
    HttpResponse<String> answer = send("OPTIONS", "/health");

    assertNotFound(answer);
    assertThat(answer.headers().firstValue("Allow")).isEmpty();
  }

  @Test
  void trace_which_tomcat_refuses_answers_as_an_unknown_path() throws Exception {
    assertNotFound(send("TRACE", "/health"));
  }

  @Test
  void the_error_page_asked_directly_answers_as_an_unknown_path() throws Exception {
    assertNotFound(send("GET", "/error"));
  }

  @Test
  void a_handler_that_throws_answers_500_with_no_body() throws Exception {
    HttpResponse<String> answer = send("GET", "/fails");

    assertThat(answer.statusCode()).isEqualTo(500);
    assertThat(answer.headers().firstValue("Content-Type")).isEmpty();
    assertThat(answer.body()).isEmpty();
  }

  private HttpResponse<String> send(String method, String path)
      throws IOException, InterruptedException {
    try (HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
      HttpRequest request =
          HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
              .method(method, HttpRequest.BodyPublishers.noBody())
              .build();
      return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
  }

  private static MediaType contentTypeOf(HttpResponse<String> answer) {
    return MediaType.parseMediaType(answer.headers().firstValue("Content-Type").orElseThrow());
  }

  private static void assertNotFound(HttpResponse<String> answer) {
    assertThat(answer.statusCode()).isEqualTo(404);
    assertThat(contentTypeOf(answer)).isEqualTo(PLAIN_TEXT);
    assertThat(answer.body()).isEqualTo("404 Not Found");
  }
}
