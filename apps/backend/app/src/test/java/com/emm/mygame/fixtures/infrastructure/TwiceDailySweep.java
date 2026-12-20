package com.emm.mygame.fixtures.infrastructure;

import org.springframework.scheduling.annotation.Scheduled;

public class TwiceDailySweep {

  @Scheduled(cron = "0 0 6 * * *")
  @Scheduled(cron = "0 0 18 * * *")
  public void sweep() {}
}
