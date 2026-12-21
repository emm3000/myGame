package com.emm.mygame.backend.placement.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class SkipPlacementControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final PlacementRepository placements;

  SkipPlacementControllerTest(MockMvcTester mvc, JdbcClient jdbc, PlacementRepository placements) {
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
  }

  @Test
  void a_skip_stores_the_placement() {
    skip();

    assertThat(placements.find(AccountRows.ANA)).contains(new SkippedPlacement(NOW));
  }

  @Test
  void a_refused_skip_answers_409_with_no_body_and_no_content_type() {
    placements.add(AccountRows.ANA, new SkippedPlacement(YESTERDAY));

    assertThat(skip())
        .hasStatus(409)
        .hasBodyTextEqualTo("")
        .headers()
        .doesNotContainHeader(HttpHeaders.CONTENT_TYPE);
  }

  @Test
  void a_second_skip_leaves_the_first_as_it_was() {
    placements.add(AccountRows.ANA, new SkippedPlacement(YESTERDAY));

    assertThat(skip()).hasStatus(409);
    assertThat(placements.find(AccountRows.ANA)).contains(new SkippedPlacement(YESTERDAY));
  }

  @Test
  void a_skip_refused_after_a_started_band_stores_nothing() {
    jdbc.sql("insert into band_starts (player_id, band, started_at) values (?, 1, now())")
        .param(AccountRows.ANA.value())
        .update();

    assertThat(skip()).hasStatus(409);
    assertThat(placements.find(AccountRows.ANA)).isEmpty();
  }

  private MvcTestResult skip() {
    return mvc.post()
        .uri("/placement/skip")
        .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
        .exchange();
  }
}
