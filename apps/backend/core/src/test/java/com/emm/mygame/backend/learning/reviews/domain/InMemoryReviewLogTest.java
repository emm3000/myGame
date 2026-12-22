package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.List;

class InMemoryReviewLogTest extends ReviewLogContractTest {

  private final InMemoryReviewLog reviewLog = new InMemoryReviewLog();

  @Override
  protected ReviewLog reviewLog() {
    return reviewLog;
  }

  @Override
  protected List<String> findLoggedAnswers(PlayerId playerId) {
    return reviewLog.entries().stream()
        .filter(entry -> entry.playerId().equals(playerId))
        .map(entry -> entry.answer().text())
        .toList();
  }
}
