package com.emm.mygame.backend.learning;

import java.util.List;
import java.util.stream.Stream;
import org.springframework.jdbc.core.simple.JdbcClient;

public final class LearnerRows {

  private static final List<String> LEARNER_TABLES =
      List.of(
          "players",
          "cards",
          "review_log",
          "pending_reviews",
          "retained_lessons",
          "band_starts",
          "placement_scores");

  private LearnerRows() {}

  public static List<String> findAll(JdbcClient jdbc) {
    return LEARNER_TABLES.stream().flatMap(table -> findRows(jdbc, table)).toList();
  }

  private static Stream<String> findRows(JdbcClient jdbc, String table) {
    return jdbc
        .sql("select cast(stored as text) from " + table + " stored order by 1")
        .query(String.class)
        .list()
        .stream();
  }
}
