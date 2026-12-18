package com.emm.mygame.backend.platform.infrastructure.http;

import com.emm.mygame.backend.SharedPostgres;
import java.net.http.HttpRequest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OptionsRequestFilterTest extends SharedPostgres {

  private final int port;

  OptionsRequestFilterTest(@LocalServerPort int port) {
    this.port = port;
  }

  @Test
  void options_on_a_known_path_answers_as_an_unknown_one() throws Exception {
    HttpRequest options =
        RealPort.request(port, "/health")
            .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
            .build();

    RealPort.assertAnswersNotFound(RealPort.send(options));
  }

  @Test
  void a_cors_preflight_answers_as_an_unknown_path() throws Exception {
    HttpRequest preflight =
        RealPort.request(port, "/nowhere")
            .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
            .header("Origin", "https://elsewhere.example")
            .header("Access-Control-Request-Method", "GET")
            .build();

    RealPort.assertAnswersNotFound(RealPort.send(preflight));
  }
}
