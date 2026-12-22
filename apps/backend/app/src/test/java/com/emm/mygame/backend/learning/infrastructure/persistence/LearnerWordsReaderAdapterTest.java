package com.emm.mygame.backend.learning.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.domain.CardRepository;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.learning.words.domain.CardWithReviews;
import com.emm.mygame.backend.learning.words.domain.LearnerWordsReader;
import com.emm.mygame.backend.learning.words.domain.LearnerWordsReaderContractTest;
import com.emm.mygame.backend.learning.words.domain.LoggedRating;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class LearnerWordsReaderAdapterTest extends SharedPostgres {

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();
  private static final int REVIEWS_PER_WORD = 6;

  private final LearnerWordsReader words;
  private final CardRepository cards;
  private final JdbcClient jdbc;

  LearnerWordsReaderAdapterTest(LearnerWordsReader words, CardRepository cards, JdbcClient jdbc) {
    this.words = words;
    this.cards = cards;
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
  void clear_the_players() {
    AccountRows.clear(jdbc);
  }

  @Test
  void reads_the_words_of_a_learner_with_one_statement() {
    AccountRows.register(jdbc, AccountRows.ANA);
    var card = new EnteredCard(Instant.parse("2026-12-20T08:00:00Z"));
    cards.saveAll(
        AccountRows.ANA,
        List.of(
            new HeldCard("food", card), new HeldCard("school", card), new HeldCard("work", card)));
    for (String wordId : List.of("food", "school", "work")) {
      logReview(AccountRows.ANA, wordId, "good", "2026-12-20T09:00:00Z");
    }
    STATEMENTS.clear();

    List<CardWithReviews> read = readCards();

    assertThat(STATEMENTS).hasSize(1);
    assertThat(read)
        .hasSize(3)
        .allSatisfy(withReviews -> assertThat(withReviews.latestReviews()).hasSize(1));
  }

  @Test
  void orders_two_reviews_of_one_millisecond_by_their_microseconds() {
    holdSchool();
    logReview(AccountRows.ANA, "school", "good", "2026-12-20T09:00:00.123999Z");
    logReview(AccountRows.ANA, "school", "again", "2026-12-20T09:00:00.123001Z");

    assertThat(readCards().getFirst().latestReviews())
        .extracting(LoggedRating::rating)
        .containsExactly(MemoryRating.GOOD, MemoryRating.AGAIN);
  }

  @Test
  void reads_the_instant_of_a_review_without_its_digits_below_the_millisecond() {
    holdSchool();
    logReview(AccountRows.ANA, "school", "good", "2026-12-20T09:00:00.123999Z");

    assertThat(readCards().getFirst().latestReviews())
        .containsExactly(
            new LoggedRating(MemoryRating.GOOD, Instant.parse("2026-12-20T09:00:00.123Z")));
  }

  private List<CardWithReviews> readCards() {
    return words.find(AccountRows.ANA, REVIEWS_PER_WORD).orElseThrow().cards();
  }

  private void holdSchool() {
    AccountRows.register(jdbc, AccountRows.ANA);
    var card = new EnteredCard(Instant.parse("2026-12-20T08:00:00Z"));
    cards.saveAll(AccountRows.ANA, List.of(new HeldCard("school", card)));
  }

  private void logReview(PlayerId playerId, String wordId, String rating, String reviewedAt) {
    jdbc.sql(
            """
            insert into review_log
              (player_id, word_id, reviewed_at, format, answer, hint_shown, rating,
               before_state, before_step, before_entered_at,
               after_state, after_step, after_stability, after_difficulty,
               after_last_review_at, after_last_rating, after_entered_at)
            select :playerId, :wordId, at, 'recognition', 'school', false, rating,
              'learning', 0, at, 'learning', 1, 2.3, 5, at, rating, at
            from (values (cast(:reviewedAt as timestamptz), cast(:rating as memory_rating)))
              as review (at, rating)
            """)
        .param("playerId", playerId.value())
        .param("wordId", wordId)
        .param("reviewedAt", reviewedAt)
        .param("rating", rating)
        .update();
  }

  @Nested
  class OnPostgres extends LearnerWordsReaderContractTest {

    @Override
    protected LearnerWordsReader words() {
      return words;
    }

    @Override
    protected void register(PlayerId playerId, Scaffold scaffold) {
      AccountRows.register(
          jdbc, new Player(playerId, playerId.value() + "@example.com", scaffold, 0, null));
    }

    @Override
    protected void hold(PlayerId playerId, List<HeldCard> held) {
      cards.saveAll(playerId, held);
    }

    @Override
    protected void log(PlayerId playerId, String wordId, List<LoggedRating> reviews) {
      for (LoggedRating review : reviews) {
        logReview(
            playerId,
            wordId,
            review.rating().name().toLowerCase(Locale.ROOT),
            review.reviewedAt().toString());
      }
    }
  }
}
