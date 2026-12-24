package com.emm.mygame.backend.placement.application.beginplacement;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class BeginPlacementRaceTest extends SharedPostgres {

  private static final Instant FAR_AHEAD = Instant.parse("2099-01-01T00:00:00Z");
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  BeginPlacementRaceTest(MockMvcTester mvc, JdbcClient jdbc, TransactionOperations transactions) {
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
  void of_two_begins_at_once_the_second_waits_for_the_first_and_is_refused() {
    Race<Integer> race =
        race(
            transactions,
            jdbc,
            () -> assertThat(statusOfBeginWith("phone-session")).isEqualTo(200),
            () -> CompletableFuture.supplyAsync(() -> statusOfBeginWith("tablet-session")));

    assertThat(race.second()).succeedsWithin(SECOND_ENDS_WITHIN).isEqualTo(409);
    assertThatTheSecondWaitedForThePlayer(race);
    assertThat(storedWords()).isEqualTo(60);
  }

  private int storedWords() {
    return jdbc.sql("select count(*) from placement_words").query(Integer.class).single();
  }

  private int statusOfBeginWith(String session) {
    return mvc.post()
        .uri("/placement")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session)
        .exchange()
        .getResponse()
        .getStatus();
  }
}
