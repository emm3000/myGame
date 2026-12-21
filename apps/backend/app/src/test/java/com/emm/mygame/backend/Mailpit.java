package com.emm.mygame.backend;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.util.List;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

public final class Mailpit {

  private static final int SMTP_PORT = 1025;
  private static final int HTTP_PORT = 8025;
  private static final String VERIFY_LINK = "http://localhost:3259/verify-email?token=";
  private static final String RESET_LINK = "http://localhost:3259/reset-password?token=";
  private static final DockerImageName CI_IMAGE =
      DockerImageName.parse(
          "ghcr.io/axllent/mailpit:v1.31.3@sha256:ed9b00c609e77e99c79b93f1178255ebc271868920f2c69a8d166bd5634ed10d");

  private static final GenericContainer<?> CONTAINER =
      new GenericContainer<>(CI_IMAGE)
          .withEnv("MP_SMTP_DISABLE_RDNS", "true")
          .withExposedPorts(SMTP_PORT, HTTP_PORT)
          .waitingFor(Wait.forHttp("/readyz").forPort(HTTP_PORT));

  static {
    CONTAINER.start();
  }

  public record Address(
      @JsonProperty("Name") String name, @JsonProperty("Address") String address) {}

  public record Message(
      @JsonProperty("ID") String id,
      @JsonProperty("From") Address from,
      @JsonProperty("To") List<Address> to,
      @JsonProperty("Subject") String subject,
      @JsonProperty("Text") String text) {

    public String verifyToken() {
      return tokenAfter(VERIFY_LINK);
    }

    public String resetToken() {
      return tokenAfter(RESET_LINK);
    }

    private String tokenAfter(String linkStart) {
      List<String> links = text.lines().filter(line -> line.startsWith(linkStart)).toList();
      if (links.size() != 1) {
        throw new AssertionError("the mail holds " + links.size() + " links to " + linkStart);
      }
      return links.getFirst().substring(linkStart.length()).strip();
    }
  }

  private record Inbox(List<Message> messages) {}

  private Mailpit() {}

  public static String smtpUrl() {
    return "smtp://" + CONTAINER.getHost() + ":" + CONTAINER.getMappedPort(SMTP_PORT);
  }

  public static void empty() {
    http().delete().uri("/api/v1/messages").retrieve().toBodilessEntity();
  }

  public static List<Message> messages() {
    Inbox inbox = http().get().uri("/api/v1/messages").retrieve().body(Inbox.class);
    return inbox.messages().stream().map(Message::id).map(Mailpit::message).toList();
  }

  private static Message message(String id) {
    return http().get().uri("/api/v1/message/{id}", id).retrieve().body(Message.class);
  }

  private static RestClient http() {
    var requests = new JdkClientHttpRequestFactory();
    requests.setReadTimeout(Duration.ofSeconds(5));
    String url = "http://" + CONTAINER.getHost() + ":" + CONTAINER.getMappedPort(HTTP_PORT);
    return RestClient.builder().baseUrl(url).requestFactory(requests).build();
  }
}
