package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.account.domain.ChromeProgressReader;
import com.emm.mygame.backend.account.domain.ChromeProgressReaderContractTest;
import com.emm.mygame.backend.account.domain.PlayerId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class ChromeProgressReaderAdapterTest extends SharedPostgres {

  private final ChromeProgressReader chromeProgress;
  private final JdbcClient jdbc;

  ChromeProgressReaderAdapterTest(ChromeProgressReader chromeProgress, JdbcClient jdbc) {
    this.chromeProgress = chromeProgress;
    this.jdbc = jdbc;
  }

  @Nested
  class OnPostgres extends ChromeProgressReaderContractTest {

    @BeforeEach
    void register_the_players() {
      AccountRows.clear(jdbc);
      AccountRows.register(jdbc, ANA);
      AccountRows.register(jdbc, BRUNO);
    }

    @Override
    protected ChromeProgressReader chromeProgress() {
      return chromeProgress;
    }

    @Override
    protected void holdCard(PlayerId playerId, String wordId) {
      jdbc.sql(
              """
              insert into cards (player_id, word_id, state, step, entered_at)
              values (?, ?, 'learning', 0, '2026-12-20T08:00:00Z')
              """)
          .params(playerId.value(), wordId)
          .update();
    }

    @Override
    protected void retainLesson(PlayerId playerId, String lessonId) {
      jdbc.sql("insert into retained_lessons values (?, ?, '2026-12-20T08:00:00Z')")
          .params(playerId.value(), lessonId)
          .update();
    }
  }
}
