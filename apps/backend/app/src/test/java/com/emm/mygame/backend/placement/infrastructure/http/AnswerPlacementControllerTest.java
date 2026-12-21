package com.emm.mygame.backend.placement.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class AnswerPlacementControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));

  @TestBean private Clock clock;

  private static final String RIGHT_CHOICE = "5656d7ff";

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final PlacementRepository placements;

  AnswerPlacementControllerTest(
      MockMvcTester mvc, JdbcClient jdbc, PlacementRepository placements) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.placements = placements;
  }

  static Clock clock() {
    return Clock.fixed(NOW, ZoneOffset.UTC);
  }

  @BeforeEach
  void sign_ana_in() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(jdbc, TokenDigest.of("phone-session"), NOW.plus(Duration.ofDays(1)));
    placements.add(AccountRows.ANA, takenWith());
  }

  @Test
  void an_answer_stores_the_score() {
    assertThat(answer("1", RIGHT_CHOICE)).hasStatus(200);

    assertThat(placements.find(AccountRows.ANA))
        .contains(takenWith(new PlacementScore(Band.ONE, 1, NOW)));
  }

  @ParameterizedTest
  @CsvSource({
    "1e400, 5656d7ff, 400",
    "'\"NaN\"', 5656d7ff, 400",
    "1.5, 5656d7ff, 400",
    "1, word-1, 400",
    "2, 5656d7ff, 409"
  })
  void a_refused_answer_has_no_body(String band, String choiceId, int status) {
    assertThat(answer(band, choiceId))
        .hasStatus(status)
        .hasBodyTextEqualTo("")
        .headers()
        .doesNotContainHeader(HttpHeaders.CONTENT_TYPE);
  }

  @ParameterizedTest
  @CsvSource({"1.5, 5656d7ff", "1, word-1", "2, 5656d7ff"})
  void a_refused_answer_stores_no_score(String band, String choiceId) {
    answer(band, choiceId);

    assertThat(placements.find(AccountRows.ANA)).contains(takenWith());
  }

  private static TakenPlacement takenWith(PlacementScore... scores) {
    return new TakenPlacement(
        YESTERDAY, List.of(new PlacementSample(Band.ONE, List.of("word-1"))), List.of(scores));
  }

  private MvcTestResult answer(String band, String choiceId) {
    return mvc.post()
        .uri("/placement/answers")
        .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
        .contentType(MediaType.APPLICATION_JSON)
        .content(
            """
            {"band":%s,"answers":[{"wordId":"word-1","choiceId":"%s"}]}\
            """
                .formatted(band, choiceId))
        .exchange();
  }
}
