package com.emm.mygame.backend.learning.frames.infrastructure.http;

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
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class ReadKeepGoingFramesControllerTest extends SharedPostgres {

  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final List<String> LEARNER_TABLES =
      List.of(
          "players",
          "cards",
          "review_log",
          "pending_reviews",
          "retained_lessons",
          "band_starts",
          "placement_scores");

  @TestBean private Clock clock;

  private final MockMvcTester mvc;
  private final CardRepository cards;
  private final PendingReviewRepository pendingReviews;
  private final JdbcClient jdbc;

  ReadKeepGoingFramesControllerTest(
      MockMvcTester mvc,
      CardRepository cards,
      PendingReviewRepository pendingReviews,
      JdbcClient jdbc) {
    this.mvc = mvc;
    this.cards = cards;
    this.pendingReviews = pendingReviews;
    this.jdbc = jdbc;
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
  void a_read_changes_no_row_of_the_learner() {
    cards.saveAll(
        AccountRows.ANA, List.of(farFromItsReview("word-38"), farFromItsReview("word-62")));
    pendingReviews.saveAll(
        AccountRows.ANA, Map.of("word-38", new PendingReview(true, null, null, null)));
    List<String> before = findLearnerRows();

    assertThat(
            mvc.get()
                .uri("/frames")
                .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
                .exchange())
        .hasStatus(200)
        .bodyJson()
        .extractingPath("$.words[*].wordId")
        .asArray()
        .containsExactlyInAnyOrder("word-38", "word-62");

    assertThat(findLearnerRows()).isEqualTo(before);
  }

  private static HeldCard farFromItsReview(String wordId) {
    var memory = new RecalledMemory(30, 5, NOW, MemoryRating.GOOD);
    return new HeldCard(wordId, new CardInReview(NOW, memory, false));
  }

  private List<String> findLearnerRows() {
    return LEARNER_TABLES.stream().flatMap(this::findRows).toList();
  }

  private Stream<String> findRows(String table) {
    return jdbc
        .sql("select cast(stored as text) from " + table + " stored order by 1")
        .query(String.class)
        .list()
        .stream();
  }
}
