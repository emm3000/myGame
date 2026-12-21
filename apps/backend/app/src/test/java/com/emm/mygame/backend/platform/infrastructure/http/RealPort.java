package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

public final class RealPort {

  private static final MediaType PLAIN_TEXT = MediaType.parseMediaType("text/plain; charset=UTF-8");

  private RealPort() {}

  public static HttpRequest.Builder request(int port, String path) {
    return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
        .timeout(Duration.ofSeconds(5));
  }

  public static HttpResponse<String> send(HttpRequest request)
      throws IOException, InterruptedException {
    try (HttpClient client =
        HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build()) {
      return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
  }

  static void assertAnswersNotFound(HttpResponse<String> answer) {
    assertThat(answer.statusCode()).isEqualTo(404);
    assertThat(answer.headers().firstValue(HttpHeaders.CONTENT_TYPE).map(MediaType::parseMediaType))
        .contains(PLAIN_TEXT);
    assertThat(answer.body()).isEqualTo("404 Not Found");
    assertThat(answer.headers().firstValue(HttpHeaders.ALLOW)).isEmpty();
  }
}
