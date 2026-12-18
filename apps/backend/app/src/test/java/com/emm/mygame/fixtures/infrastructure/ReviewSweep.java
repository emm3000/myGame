package com.emm.mygame.fixtures.infrastructure;

import org.springframework.scheduling.annotation.Scheduled;

public class ReviewSweep {

  @Scheduled(fixedRate = 60_000)
  public void sweep() {}
}
