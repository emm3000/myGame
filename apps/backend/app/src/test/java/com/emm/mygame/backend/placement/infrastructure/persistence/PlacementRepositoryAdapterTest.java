package com.emm.mygame.backend.placement.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.placement.domain.PlacementAlreadyStoredException;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementRepositoryContractTest;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import com.emm.mygame.backend.placement.domain.PlacementScoreAlreadyStoredException;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.IntStream;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class PlacementRepositoryAdapterTest extends SharedPostgres {

  private static final SkippedPlacement SKIP =
      new SkippedPlacement(Instant.parse("2026-12-20T08:00:00Z"));

  private static final List<String> STATEMENTS = new CopyOnWriteArrayList<>();

  private final PlacementRepository placements;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  PlacementRepositoryAdapterTest(
      PlacementRepository placements, JdbcClient jdbc, TransactionOperations transactions) {
    this.placements = placements;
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
    AccountRows.register(jdbc, AccountRows.ANA);
  }

  @Test
  void refuses_a_second_placement_before_the_callers_transaction_ends() {
    placements.add(AccountRows.ANA, SKIP);

    transactions.executeWithoutResult(transaction -> {
      assertThatThrownBy(() -> placements.add(AccountRows.ANA, SKIP))
          .isInstanceOf(PlacementAlreadyStoredException.class);
      transaction.setRollbackOnly();
    });
  }

  @Test
  void refuses_a_second_score_for_a_band_before_the_callers_transaction_ends() {
    var score = new PlacementScore(Band.ONE, 29, Instant.parse("2026-12-20T08:10:00Z"));
    placements.add(AccountRows.ANA, taken());
    placements.addScore(AccountRows.ANA, score);

    transactions.executeWithoutResult(transaction -> {
      assertThatThrownBy(() -> placements.addScore(AccountRows.ANA, score))
          .isInstanceOf(PlacementScoreAlreadyStoredException.class);
      transaction.setRollbackOnly();
    });
  }

  @Test
  void a_placement_of_an_unknown_player_is_not_one_already_stored() {
    var nobody = new PlayerId(new UUID(0, 9));

    assertThatThrownBy(() -> placements.add(nobody, SKIP))
        .isNotInstanceOf(PlacementAlreadyStoredException.class);
  }

  @Test
  void stores_sixty_words_with_one_prepared_insert_and_no_select() {
    STATEMENTS.clear();

    placements.add(AccountRows.ANA, taken(sampleOfThirty(Band.ONE), sampleOfThirty(Band.TWO)));

    assertThat(STATEMENTS)
        .extracting(sql -> sql.split("\\(")[0].strip())
        .containsExactly("insert into placements", "insert into placement_words");
  }

  @Test
  void leaves_no_placement_when_its_words_cannot_be_stored() {
    TakenPlacement sameWordTwice = taken(new PlacementSample(Band.ONE, List.of("word", "word")));

    assertThatThrownBy(() -> placements.add(AccountRows.ANA, sameWordTwice))
        .isInstanceOf(DataIntegrityViolationException.class);

    assertThat(placements.find(AccountRows.ANA)).isEmpty();
  }

  private static TakenPlacement taken(PlacementSample... samples) {
    return new TakenPlacement(Instant.parse("2026-12-20T08:00:00Z"), List.of(samples), List.of());
  }

  private static PlacementSample sampleOfThirty(Band band) {
    List<String> wordIds =
        IntStream.rangeClosed(1, 30).mapToObj(number -> "word-" + number).toList();
    return new PlacementSample(band, wordIds);
  }

  @Nested
  class OnPostgres extends PlacementRepositoryContractTest {

    @BeforeEach
    void register_bruno() {
      AccountRows.register(jdbc, BRUNO);
    }

    @Override
    protected PlacementRepository placements() {
      return placements;
    }
  }
}
