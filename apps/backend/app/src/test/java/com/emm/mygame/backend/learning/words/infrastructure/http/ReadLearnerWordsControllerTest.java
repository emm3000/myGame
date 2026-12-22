package com.emm.mygame.backend.learning.words.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.TokenDigest;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest(properties = "mygame.lessons=classpath:record-lessons/")
@AutoConfigureMockMvc
class ReadLearnerWordsControllerTest extends SharedPostgres {

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();
  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");
  private static final List<String> TAUGHT_WORD_IDS =
      List.of("lesson-1-1", "lesson-2-1", "word-38", "word-32", "word-60", "word-53", "word-48");
  private static final List<String> LEARNER_TABLES =
      List.of("players", "cards", "review_log", "pending_reviews", "retained_lessons");

  private final MockMvcTester mvc;
  private final CardRepository cards;
  private final PendingReviewRepository pendingReviews;
  private final JdbcClient jdbc;

  ReadLearnerWordsControllerTest(
      MockMvcTester mvc,
      CardRepository cards,
      PendingReviewRepository pendingReviews,
      JdbcClient jdbc) {
    this.mvc = mvc;
    this.cards = cards;
    this.pendingReviews = pendingReviews;
    this.jdbc = jdbc;
  }

  @TestConfiguration
  static class RecordedStatements {

    @Bean
    HibernatePropertiesCustomizer recordStatements() {
      StatementInspector inspector =
          sql -> {
            STATEMENTS.add(sql);
            return sql;
          };
      return properties -> properties.put(JdbcSettings.STATEMENT_INSPECTOR, inspector);
    }
  }

  @BeforeEach
  void sign_ana_in() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    AccountRows.openSession(
        jdbc, TokenDigest.of("phone-session"), Instant.parse("2099-01-01T00:00:00Z"));
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 7})
  void reads_any_number_of_words_with_one_statement_after_the_sessions(int wordCount) {
    holdReviewedWords(TAUGHT_WORD_IDS.subList(0, wordCount));
    STATEMENTS.clear();

    assertThat(readWords()).hasStatus(200);

    assertThat(STATEMENTS)
        .satisfiesExactly(
            session -> assertThat(session).contains("update sessions"),
            words -> assertThat(words).contains("from players player"));
  }

  @Test
  void a_read_changes_no_row_of_the_learner() {
    holdReviewedWords(TAUGHT_WORD_IDS);
    pendingReviews.saveAll(
        AccountRows.ANA, Map.of("word-38", new PendingReview(true, null, null, null)));
    List<String> before = findLearnerRows();

    assertThat(readWords()).hasStatus(200);

    assertThat(findLearnerRows()).isEqualTo(before);
  }

  private MvcTestResult readWords() {
    return mvc.get()
        .uri("/words")
        .header(HttpHeaders.AUTHORIZATION, "Bearer phone-session")
        .exchange();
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

  private void holdReviewedWords(List<String> wordIds) {
    cards.saveAll(
        AccountRows.ANA,
        wordIds.stream().map(id -> new HeldCard(id, new EnteredCard(ENTERED_AT))).toList());
    wordIds.forEach(this::logReview);
  }

  private void logReview(String wordId) {
    jdbc.sql(
            """
            insert into review_log
              (player_id, word_id, reviewed_at, format, answer, hint_shown, rating,
               before_state, before_step, before_entered_at,
               after_state, after_step, after_stability, after_difficulty,
               after_last_review_at, after_last_rating, after_entered_at)
            select :playerId, :wordId, at, 'recognition', 'home', false, 'good',
              'learning', 0, at, 'learning', 1, 2.3, 5, at, 'good', at
            from (values (timestamptz '2026-11-11T09:00:00Z')) as review (at)
            """)
        .param("playerId", AccountRows.ANA.value())
        .param("wordId", wordId)
        .update();
  }
}
