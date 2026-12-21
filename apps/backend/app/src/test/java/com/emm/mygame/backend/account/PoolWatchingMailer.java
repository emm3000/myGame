package com.emm.mygame.backend.account;

import com.emm.mygame.backend.account.mail.domain.Mail;
import com.emm.mygame.backend.account.mail.domain.MailDelivery;
import com.emm.mygame.backend.account.mail.domain.Mailer;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

public final class PoolWatchingMailer implements Mailer {

  private final HikariDataSource pool;
  private final List<Integer> connectionsInUse = new ArrayList<>();

  private PoolWatchingMailer(HikariDataSource pool) {
    this.pool = pool;
  }

  @TestConfiguration
  public static class UnreachableMailServer {

    @Bean
    @Primary
    PoolWatchingMailer poolWatchingMailer(DataSource dataSource) throws SQLException {
      return new PoolWatchingMailer(dataSource.unwrap(HikariDataSource.class));
    }
  }

  public List<Integer> connectionsInUseAtEachSend() {
    return List.copyOf(connectionsInUse);
  }

  public void forgetEarlierSends() {
    connectionsInUse.clear();
  }

  @Override
  public MailDelivery send(Mail mail) {
    connectionsInUse.add(pool.getHikariPoolMXBean().getActiveConnections());
    return MailDelivery.FAILED;
  }
}
