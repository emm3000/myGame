package com.emm.mygame.backend.platform.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.time.Duration;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;

@SpringBootTest
class DataSourceTest extends SharedPostgres {

  private final JdbcClient jdbc;
  private final HikariDataSource pool;
  private final ObjectProvider<OpenEntityManagerInViewInterceptor> openInView;

  DataSourceTest(
      JdbcClient jdbc,
      DataSource dataSource,
      ObjectProvider<OpenEntityManagerInViewInterceptor> openInView)
      throws SQLException {
    this.jdbc = jdbc;
    this.pool = dataSource.unwrap(HikariDataSource.class);
    this.openInView = openInView;
  }

  @Test
  void the_context_starts_on_postgres() {
    String version = jdbc.sql("select version()").query(String.class).single();

    assertThat(version).startsWith("PostgreSQL 18.6");
  }

  @Test
  void the_pool_holds_at_most_five_connections() {
    assertThat(pool.getMaximumPoolSize()).isEqualTo(5);
  }

  @Test
  void the_pool_keeps_one_idle_connection() {
    assertThat(pool.getMinimumIdle()).isEqualTo(1);
  }

  @Test
  void a_request_waits_eight_seconds_for_a_connection() {
    assertThat(pool.getConnectionTimeout()).isEqualTo(Duration.ofSeconds(8).toMillis());
  }

  @Test
  void a_connection_is_retired_before_neon_can_suspend_under_it() {
    assertThat(pool.getMaxLifetime()).isEqualTo(Duration.ofSeconds(270).toMillis());
  }

  @Test
  void an_idle_connection_beyond_the_first_is_closed_after_a_minute() {
    assertThat(pool.getIdleTimeout()).isEqualTo(Duration.ofMinutes(1).toMillis());
  }

  @Test
  void no_request_keeps_a_persistence_context_open() {
    assertThat(openInView.stream()).isEmpty();
  }
}
