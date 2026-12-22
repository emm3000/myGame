package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.PendingReviewRepositoryContractTest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class PendingReviewRepositoryAdapterTest extends SharedPostgres {

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();

  private final PendingReviewRepository pendingReviews;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  PendingReviewRepositoryAdapterTest(
      PendingReviewRepository pendingReviews, JdbcClient jdbc, TransactionOperations transactions) {
    this.pendingReviews = pendingReviews;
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
  void register_ana() {
    AccountRows.clear(jdbc);
    registerWithCards(AccountRows.ANA);
  }

  @Test
  void saves_several_pending_reviews_with_one_statement() {
    STATEMENTS.clear();

    pendingReviews.saveAll(
        AccountRows.ANA, Map.of("school", PendingReview.fresh(), "food", PendingReview.fresh()));

    assertThat(STATEMENTS).singleElement().asString().startsWith("insert into pending_reviews");
    assertThat(pendingReviews.findPendingReviews(AccountRows.ANA)).hasSize(2);
  }

  @Test
  void sends_no_statement_for_a_save_of_none() {
    STATEMENTS.clear();

    pendingReviews.saveAll(AccountRows.ANA, Map.of());

    assertThat(STATEMENTS).isEmpty();
  }

  @Test
  void reads_the_saved_pending_review_again_in_the_transaction_that_replaced_it() {
    pendingReviews.saveAll(AccountRows.ANA, Map.of("school", PendingReview.fresh()));

    Optional<PendingReview> readAgain =
        transactions.execute(_ -> {
          pendingReviews.find(AccountRows.ANA, "school");
          pendingReviews.saveAll(
              AccountRows.ANA, Map.of("school", new PendingReview(true, null, null, null)));
          return pendingReviews.find(AccountRows.ANA, "school");
        });

    assertThat(readAgain).get().extracting(PendingReview::isHintShown).isEqualTo(true);
  }

  @Test
  void finds_no_deleted_pending_review_in_the_transaction_that_deleted_it() {
    pendingReviews.saveAll(AccountRows.ANA, Map.of("school", PendingReview.fresh()));

    Optional<PendingReview> readAgain =
        transactions.execute(_ -> {
          pendingReviews.find(AccountRows.ANA, "school");
          pendingReviews.delete(AccountRows.ANA, "school");
          return pendingReviews.find(AccountRows.ANA, "school");
        });

    assertThat(readAgain).isEmpty();
  }

  private void registerWithCards(PlayerId playerId) {
    AccountRows.register(jdbc, playerId);
    jdbc.sql(
            """
            insert into cards (player_id, word_id, state, step, entered_at)
            select ?, word_id, 'learning', 0, '2026-12-20T08:00:00Z'
            from unnest(array['school', 'food']) as word_id
            """)
        .param(playerId.value())
        .update();
  }

  @Nested
  class OnPostgres extends PendingReviewRepositoryContractTest {

    @BeforeEach
    void register_bruno() {
      registerWithCards(BRUNO);
    }

    @Override
    protected PendingReviewRepository pendingReviews() {
      return pendingReviews;
    }
  }
}
