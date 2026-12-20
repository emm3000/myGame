package com.emm.mygame.fixtures.application;

import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnswerReview {

  private final Clock clock;

  public AnswerReview(Clock clock) {
    this.clock = clock;
  }

  @Transactional
  public AnsweredReview execute(AnswerReviewCommand command) {
    return new AnsweredReview(command.rating(), Instant.now(clock));
  }
}
