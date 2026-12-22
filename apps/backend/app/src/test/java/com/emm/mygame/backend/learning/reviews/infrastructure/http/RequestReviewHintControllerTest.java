package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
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
class RequestReviewHintControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");
  private static final String DINNER = "word-38";
  private static final String SHOWN_FRAME = "This is my ____.";

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final JdbcClient jdbc;
  private final CardRepository cards;
  private final PendingReviewRepository pendingReviews;

  RequestReviewHintControllerTest(
      MockMvcTester mvc,
      JdbcClient jdbc,
      CardRepository cards,
      PendingReviewRepository pendingReviews) {
    this.mvc = mvc;
    this.jdbc = jdbc;
    this.cards = cards;
    this.pendingReviews = pendingReviews;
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
  void a_hint_is_stored_beside_the_frame_and_the_near_miss() {
    holdDinnerReviewedAt(NOW.minus(Duration.ofDays(1)));
    pendingReviews.saveAll(
        AccountRows.ANA, Map.of(DINNER, new PendingReview(false, SHOWN_FRAME, "diner", null)));

    assertThat(hintDinner()).hasStatus(200);

    assertThat(pendingReviews.find(AccountRows.ANA, DINNER))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(new PendingReview(true, SHOWN_FRAME, "diner", null));
  }

  @Test
  void a_refused_hint_stores_nothing() {
    holdDinnerReviewedAt(NOW);

    assertThat(hintDinner()).hasStatus(409);

    assertThat(pendingReviews.findPendingReviews(AccountRows.ANA)).isEmpty();
  }

  private void holdDinnerReviewedAt(Instant lastReviewAt) {
    var memory = new RecalledMemory(1, 5, lastReviewAt, MemoryRating.GOOD);
    var card = new CardInReview(NOW.minus(Duration.ofDays(3)), memory, false);
    cards.saveAll(AccountRows.ANA, List.of(new HeldCard(DINNER, card)));
  }

  private MvcTestResult hintDinner() {
    return mvc.post()
        .uri("/reviews/" + DINNER + "/hint")
        .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
        .exchange();
  }
}
