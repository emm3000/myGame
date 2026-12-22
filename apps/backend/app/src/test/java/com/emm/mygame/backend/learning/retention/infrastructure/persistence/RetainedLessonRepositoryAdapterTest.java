package com.emm.mygame.backend.learning.retention.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.account.AccountRows;
import com.emm.mygame.backend.learning.retention.domain.RetainedLesson;
import com.emm.mygame.backend.learning.retention.domain.RetainedLessonRepository;
import com.emm.mygame.backend.learning.retention.domain.RetainedLessonRepositoryContractTest;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class RetainedLessonRepositoryAdapterTest extends SharedPostgres {

  private final RetainedLessonRepository retainedLessons;
  private final JdbcClient jdbc;

  RetainedLessonRepositoryAdapterTest(RetainedLessonRepository retainedLessons, JdbcClient jdbc) {
    this.retainedLessons = retainedLessons;
    this.jdbc = jdbc;
  }

  @Test
  void orders_by_the_microseconds_its_answer_drops() {
    AccountRows.clear(jdbc);
    AccountRows.register(jdbc, AccountRows.ANA);
    jdbc.sql(
            """
            insert into retained_lessons (player_id, lesson_id, retained_at)
            values
              (:playerId, 'lesson-1', '2026-12-20T08:00:00.123789Z'),
              (:playerId, 'lesson-2', '2026-12-20T08:00:00.123456Z')
            """)
        .param("playerId", AccountRows.ANA.value())
        .update();

    Instant answered = Instant.parse("2026-12-20T08:00:00.123Z");
    assertThat(retainedLessons.findRetainedLessons(AccountRows.ANA))
        .containsExactly(
            new RetainedLesson("lesson-2", answered), new RetainedLesson("lesson-1", answered));
  }

  @Nested
  class OnPostgres extends RetainedLessonRepositoryContractTest {

    @BeforeEach
    void register_the_players() {
      AccountRows.clear(jdbc);
      AccountRows.register(jdbc, ANA);
      AccountRows.register(jdbc, BRUNO);
    }

    @Override
    protected RetainedLessonRepository retainedLessons() {
      return retainedLessons;
    }
  }
}
