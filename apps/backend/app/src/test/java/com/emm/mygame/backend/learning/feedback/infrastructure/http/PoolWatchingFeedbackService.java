package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import com.emm.mygame.backend.learning.feedback.domain.FeedbackAnswer;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackEnd;
import com.emm.mygame.backend.learning.feedback.domain.NaturalSentence;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackService;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

final class PoolWatchingFeedbackService implements SentenceFeedbackService {

  private final HikariDataSource pool;
  private final List<Integer> connectionsInUse = new ArrayList<>();

  private PoolWatchingFeedbackService(HikariDataSource pool) {
    this.pool = pool;
  }

  @TestConfiguration
  static class NoAiService {

    @Bean
    @Primary
    PoolWatchingFeedbackService poolWatchingFeedbackService(DataSource dataSource)
        throws SQLException {
      return new PoolWatchingFeedbackService(dataSource.unwrap(HikariDataSource.class));
    }
  }

  List<Integer> connectionsInUseAtEachCall() {
    return List.copyOf(connectionsInUse);
  }

  @Override
  public FeedbackEnd ask(OwnSentence sentence) {
    connectionsInUse.add(pool.getHikariPoolMXBean().getActiveConnections());
    return new FeedbackAnswer(new NaturalSentence(), "model", "prompt", "served", 400, 100, 80);
  }
}
