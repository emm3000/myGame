package com.emm.mygame.backend;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

public final class RecordedStatements {

  private final List<String> statements = new CopyOnWriteArrayList<>();

  private RecordedStatements() {}

  @TestConfiguration
  public static class Recorder {

    @Bean
    RecordedStatements recordedStatements() {
      return new RecordedStatements();
    }

    @Bean
    HibernatePropertiesCustomizer recordStatements(RecordedStatements recorded) {
      StatementInspector inspector =
          sql -> {
            recorded.statements.add(sql);
            return sql;
          };
      return properties -> properties.put(JdbcSettings.STATEMENT_INSPECTOR, inspector);
    }
  }

  public void clear() {
    statements.clear();
  }

  public List<String> sent() {
    return List.copyOf(statements);
  }
}
