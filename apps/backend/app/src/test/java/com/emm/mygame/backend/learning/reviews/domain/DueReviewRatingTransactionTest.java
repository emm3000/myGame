package com.emm.mygame.backend.learning.reviews.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.retention.domain.RetainedLesson;
import com.emm.mygame.backend.learning.retention.domain.RetainedLessonRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class DueReviewRatingTransactionTest extends SharedPostgres {

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();
  private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");
  private static final HeldCard SCHOOL =
      new HeldCard(
          "school",
          new CardInReview(
              NOW.minus(Duration.ofDays(30)),
              new RecalledMemory(8, 5, NOW.minus(Duration.ofDays(8)), MemoryRating.GOOD),
              false));

  private final DueReviewRating rating;
  private final CardRepository cards;
  private final PendingReviewRepository pendingReviews;
  private final RetainedLessonRepository retainedLessons;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  DueReviewRatingTransactionTest(
      DueReviewRating rating,
      CardRepository cards,
      PendingReviewRepository pendingReviews,
      RetainedLessonRepository retainedLessons,
      JdbcClient jdbc,
      TransactionOperations transactions) {
    this.rating = rating;
    this.cards = cards;
    this.pendingReviews = pendingReviews;
    this.retainedLessons = retainedLessons;
    this.jdbc = jdbc;
    this.transactions = transactions;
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
  void hold_school_with_a_review_waiting() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    cards.saveAll(AccountRows.ANA, List.of(SCHOOL));
    pendingReviews.saveAll(AccountRows.ANA, Map.of("school", PendingReview.fresh()));
  }

  @Test
  void a_log_that_fails_leaves_the_card_the_pending_review_and_the_lesson_as_they_were() {
    ReviewLog failingLog =
        _ -> {
          throw new IllegalStateException("the log fails");
        };
    var failingRating =
        new DueReviewRating(
            cards, pendingReviews, failingLog, retainedLessons, MemoryTerms.DEFAULT);

    assertThatThrownBy(() -> transactions.executeWithoutResult(_ -> rateSchool(failingRating)))
        .hasMessage("the log fails");

    assertThat(cards.findCards(AccountRows.ANA)).containsExactly(SCHOOL);
    assertThat(pendingReviews.findPendingReviews(AccountRows.ANA)).containsOnlyKeys("school");
    assertThat(retainedLessons.findRetainedLessons(AccountRows.ANA)).isEmpty();
  }

  @Test
  void a_rating_that_retains_a_lesson_takes_six_statements() {
    STATEMENTS.clear();

    transactions.executeWithoutResult(_ -> rateSchool(rating));

    assertThat(STATEMENTS)
        .satisfiesExactly(
            sql -> assertThat(sql).startsWith("select ").contains(" from pending_reviews "),
            sql -> assertThat(sql).startsWith("insert into cards"),
            sql -> assertThat(sql).startsWith("delete from pending_reviews"),
            sql -> assertThat(sql).startsWith("insert into review_log"),
            sql -> assertThat(sql).startsWith("select ").contains(" from retained_lessons"),
            sql -> assertThat(sql).startsWith("insert into retained_lessons"));
    assertThat(retainedLessons.findRetainedLessons(AccountRows.ANA))
        .containsExactly(new RetainedLesson("lesson-1", NOW));
  }

  private static void rateSchool(DueReviewRating rating) {
    var word =
        new LessonWord(
            "school",
            List.of("school"),
            "escuela",
            "where children learn",
            new WordFrame("I walk to school.", "I walk to ____."),
            List.of());
    var lesson = new Lesson("lesson-1", "At school", LessonTopic.DAY_TO_DAY, List.of(word));
    var review = new DueReview(new TaughtWord(lesson, word), SCHOOL, List.of(SCHOOL));
    rating.rate(AccountRows.ANA, review, "I walk to school.", AnswerGrade.CORRECT, NOW);
  }
}
