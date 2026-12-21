package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepositoryContractTest;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class BandStartRepositoryAdapterTest extends SharedPostgres {

  private final BandStartRepository starts;
  private final JdbcClient jdbc;

  BandStartRepositoryAdapterTest(BandStartRepository starts, JdbcClient jdbc) {
    this.starts = starts;
    this.jdbc = jdbc;
  }

  @Test
  void stores_each_band_under_the_number_hono_reads() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);

    starts.addIfAbsent(AccountRows.ANA, startedOn(Band.ONE, "2026-12-20T08:00:00Z"));
    starts.addIfAbsent(AccountRows.ANA, startedOn(Band.TWO, "2026-12-21T08:00:00Z"));
    starts.addIfAbsent(AccountRows.ANA, startedOn(Band.THREE, "2026-12-22T08:00:00Z"));

    assertThat(
            jdbc.sql("select band from band_starts order by started_at")
                .query(Integer.class)
                .list())
        .containsExactly(1, 2, 3);
  }

  private static BandStart startedOn(Band band, String instant) {
    return new BandStart(band, Instant.parse(instant));
  }

  @Nested
  class OnPostgres extends BandStartRepositoryContractTest {

    @BeforeEach
    void register_the_players() {
      AccountRows.clear(jdbc);
      AccountRows.register(jdbc, ANA);
      AccountRows.register(jdbc, BRUNO);
    }

    @Override
    protected BandStartRepository starts() {
      return starts;
    }
  }
}
