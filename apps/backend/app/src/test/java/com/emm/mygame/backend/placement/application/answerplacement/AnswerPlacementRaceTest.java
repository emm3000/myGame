package com.emm.mygame.backend.placement.application.answerplacement;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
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
class AnswerPlacementRaceTest extends SharedPostgres {

  private static final Instant FAR_AHEAD = Instant.parse("2099-01-01T00:00:00Z");
  private static final Duration SECOND_ENDS_WITHIN = Duration.ofSeconds(10);

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final PlacementRepository placements;
  private final TransactionOperations transactions;

  AnswerPlacementRaceTest(
      MockMvcTester mvc,
      JdbcClient jdbc,
      PlacementRepository placements,
      TransactionOperations transactions) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.placements = placements;
    this.transactions = transactions;
  }

  @BeforeEach
  void take_a_placement_on_two_devices() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), FAR_AHEAD);
    AccountRows.openSession(jdbc, TokenDigest.of("tablet-session"), FAR_AHEAD);
    placements.add(
        AccountRows.ANA,
        new TakenPlacement(
            Instant.parse("2026-12-19T08:00:00Z"),
            List.of(new PlacementSample(Band.ONE, List.of("word-1"))),
            List.of()));
  }

  @Test
  void of_two_answers_at_once_the_second_waits_for_the_first_and_is_refused() {
    Race<Integer> race =
        race(
            transactions,
            jdbc,
            () -> assertThat(statusOfAnswerWith("phone-session")).isEqualTo(200),
            () -> CompletableFuture.supplyAsync(() -> statusOfAnswerWith("tablet-session")));

    assertThat(race.second()).succeedsWithin(SECOND_ENDS_WITHIN).isEqualTo(409);
    assertThatTheSecondWaitedForThePlayer(race);
    assertThat(storedScores()).isEqualTo(1);
  }

  private int storedScores() {
    return jdbc.sql("select count(*) from placement_scores").query(Integer.class).single();
  }

  private int statusOfAnswerWith(String session) {
    return mvc.post()
        .uri("/placement/answers")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + session)
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"band\":1,\"answers\":[{\"wordId\":\"word-1\",\"choiceId\":\"5656d7ff\"}]}")
        .exchange()
        .getResponse()
        .getStatus();
  }
}
