package com.emm.mygame.backend.platform.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class BaselineTest extends SharedPostgres {

  private final JdbcClient jdbc;

  BaselineTest(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Test
  void the_baseline_builds_the_twelve_tables_of_hono() {
    List<String> tables =
        jdbc.sql(
                """
                select table_name from information_schema.tables
                where table_schema = 'public' and table_name <> 'flyway_schema_history'
                """)
            .query(String.class)
            .list();

    assertThat(tables)
        .containsExactlyInAnyOrder(
            "players",
            "band_starts",
            "placements",
            "placement_words",
            "placement_scores",
            "cards",
            "retained_lessons",
            "pending_reviews",
            "review_log",
            "sentence_feedback_requests",
            "sessions",
            "account_tokens");
  }
}
