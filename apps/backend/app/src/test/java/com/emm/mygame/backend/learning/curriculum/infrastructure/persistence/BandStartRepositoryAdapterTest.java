package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepositoryContractTest;
import java.sql.Timestamp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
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

    @Override
    protected void store(PlayerId playerId, BandStart start) {
      jdbc.sql("insert into band_starts (player_id, band, started_at) values (?, ?, ?)")
          .params(playerId.value(), storedNumberOf(start.band()), Timestamp.from(start.startedAt()))
          .update();
    }

    private static int storedNumberOf(Band band) {
      return switch (band) {
        case ONE -> 1;
        case TWO -> 2;
        case THREE -> 3;
      };
    }
  }
}
