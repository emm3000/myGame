package com.emm.mygame.backend.placement.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.placement.domain.PlacementAlreadyStoredException;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementRepositoryContractTest;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

@SpringBootTest
class PlacementRepositoryAdapterTest extends SharedPostgres {

  private static final SkippedPlacement SKIP =
      new SkippedPlacement(Instant.parse("2026-12-20T08:00:00Z"));

  private final PlacementRepository placements;
  private final JdbcClient jdbc;
  private final TransactionOperations transactions;

  PlacementRepositoryAdapterTest(
      PlacementRepository placements, JdbcClient jdbc, TransactionOperations transactions) {
    this.placements = placements;
    this.jdbc = jdbc;
    this.transactions = transactions;
  }

  @BeforeEach
  void register_ana() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
  }

  @Test
  void refuses_a_second_placement_before_the_callers_transaction_ends() {
    placements.add(AccountRows.ANA, SKIP);

    transactions.executeWithoutResult(_ ->
        assertThatThrownBy(() -> placements.add(AccountRows.ANA, SKIP))
            .isInstanceOf(PlacementAlreadyStoredException.class));
  }

  @Test
  void a_placement_of_an_unknown_player_is_not_one_already_stored() {
    var nobody = new PlayerId(new UUID(0, 9));

    assertThatThrownBy(() -> placements.add(nobody, SKIP))
        .isNotInstanceOf(PlacementAlreadyStoredException.class);
  }

  @Test
  void a_stored_taken_placement_does_not_read_as_no_placement() {
    jdbc.sql("insert into placements (player_id, kind, decided_at) values (?, 'taken', now())")
        .param(AccountRows.ANA.value())
        .update();

    assertThatThrownBy(() -> placements.find(AccountRows.ANA))
        .hasMessageContaining("taken placement");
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
