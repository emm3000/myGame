package com.emm.mygame.backend.learning.curriculum.application.startlesson;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class StartLessonRaceTest extends SharedPostgres {

  private static final Instant FAR_AHEAD = Instant.parse("2099-01-01T00:00:00Z");
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  StartLessonRaceTest(MockMvcTester mvc, JdbcClient jdbc, TransactionOperations transactions) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @BeforeEach
  void sign_ana_in_on_two_devices() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), FAR_AHEAD);
    AccountRows.openSession(jdbc, TokenDigest.of("tablet-session"), FAR_AHEAD);
  }

  @Test
  void of_two_starts_at_once_the_second_waits_for_the_first_and_is_refused() {
    Race<Integer> race =
        race(
            transactions,
            jdbc,
            () -> assertThat(statusOfStartWith("phone-session")).isEqualTo(200),
            () -> CompletableFuture.supplyAsync(() -> statusOfStartWith("tablet-session")));

    assertThat(race.second()).succeedsWithin(SECOND_ENDS_WITHIN).isEqualTo(409);
    assertThatTheSecondWaitedForThePlayer(race);
    assertThat(storedWordIds())
        .containsExactlyInAnyOrder(
            "word-38", "word-32", "word-60", "word-53", "word-48", "word-61");
  }

  private List<String> storedWordIds() {
    return jdbc.sql("select word_id from cards").query(String.class).list();
  }

  private int statusOfStartWith(String session) {
    return mvc.post()
        .uri("/lessons")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"lessonId\":\"lesson-3\"}")
        .exchange()
        .getResponse()
        .getStatus();
  }
}
