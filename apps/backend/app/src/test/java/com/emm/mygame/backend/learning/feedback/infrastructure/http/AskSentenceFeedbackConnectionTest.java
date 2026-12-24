package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PoolWatchingFeedbackService.NoAiService.class)
class AskSentenceFeedbackConnectionTest extends SharedPostgres {

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final PoolWatchingFeedbackService service;

  AskSentenceFeedbackConnectionTest(
      MockMvcTester mvc, JdbcClient jdbc, PoolWatchingFeedbackService service) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.service = service;
  }

  @Test
  void no_connection_is_in_use_while_the_service_is_asked() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(
        jdbc, TokenDigest.of("phone-session"), Instant.parse("2099-01-01T00:00:00Z"));

    assertThat(
            mvc.post()
                .uri("/sentence-feedback")
                .cookie(new Cookie("session", "phone-session"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"wordId":"lesson-1-1","sentence":"I go home."}
                    """))
        .hasStatus(200);

    assertThat(service.connectionsInUseAtEachCall()).containsExactly(0);
  }
}
