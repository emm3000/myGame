package com.emm.mygame.backend.account;

import com.emm.mygame.backend.account.domain.InMemoryPasswordHasher;
import com.emm.mygame.backend.account.domain.PasswordHash;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

public final class PoolWatchingHasher extends InMemoryPasswordHasher {

  private final HikariDataSource pool;
  private final List<Integer> connectionsInUse = new ArrayList<>();

  private PoolWatchingHasher(HikariDataSource pool) {
    this.pool = pool;
  }

  @TestConfiguration
  public static class WatchedPool {

    @Bean
    @Primary
    PoolWatchingHasher poolWatchingHasher(DataSource dataSource) throws SQLException {
      return new PoolWatchingHasher(dataSource.unwrap(HikariDataSource.class));
    }
  }

  public List<Integer> connectionsInUseAtEachCall() {
    return List.copyOf(connectionsInUse);
  }

  public void forgetEarlierCalls() {
    connectionsInUse.clear();
  }

  @Override
  public PasswordHash hashOf(String password) {
    countConnections();
    return super.hashOf(password);
  }

  @Override
  public boolean matches(PasswordHash stored, String password) {
    countConnections();
    return super.matches(stored, password);
  }

  @Override
  public boolean matchesDecoy(String password) {
    countConnections();
    return super.matchesDecoy(password);
  }

  private void countConnections() {
    connectionsInUse.add(pool.getHikariPoolMXBean().getActiveConnections());
  }
}
