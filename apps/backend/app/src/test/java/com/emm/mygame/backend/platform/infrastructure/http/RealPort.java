package com.emm.mygame.backend.platform.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

public final class RealPort {

  static final String ADDRESS = "127.0.0.1";

  private static final MediaType PLAIN_TEXT = MediaType.parseMediaType("text/plain; charset=UTF-8");

  private RealPort() {}

  public static HttpRequest.Builder request(int port, String path) {
    return HttpRequest.newBuilder(URI.create("http://" + ADDRESS + ":" + port + path))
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

  static String readStatusLine(int port, String headerLine) throws IOException {
    return readStatusLineAfter(port, "GET /health HTTP/1.1", headerLine);
  }

  static String readStatusLineForPath(int port, String path) throws IOException {
    return readStatusLineAfter(port, "GET " + path + " HTTP/1.1", "Connection: close");
  }

  private static String readStatusLineAfter(int port, String requestLine, String headerLine)
      throws IOException {
    String request = requestLine + "\r\nHost: " + ADDRESS + "\r\n" + headerLine + "\r\n\r\n";
    try (Socket socket = new Socket()) {
      write(socket, port, request);
      return new BufferedReader(
              new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII))
          .readLine();
    }
  }

  static String readWholeAnswer(int port, String request) throws IOException {
    try (Socket socket = new Socket()) {
      write(socket, port, request);
      return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private static void write(Socket socket, int port, String request) throws IOException {
    socket.setSoTimeout(5_000);
    socket.connect(new InetSocketAddress(ADDRESS, port), 5_000);
    socket.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
  }

  static void assertAnswersNotFound(HttpResponse<String> answer) {
    assertThat(answer.statusCode()).isEqualTo(404);
    assertThat(answer.headers().firstValue(HttpHeaders.CONTENT_TYPE).map(MediaType::parseMediaType))
        .contains(PLAIN_TEXT);
    assertThat(answer.body()).isEqualTo("404 Not Found");
    assertThat(answer.headers().firstValue(HttpHeaders.ALLOW)).isEmpty();
  }
}
