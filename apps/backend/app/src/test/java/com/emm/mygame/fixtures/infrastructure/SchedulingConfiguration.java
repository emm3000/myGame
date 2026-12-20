package com.emm.mygame.fixtures.infrastructure;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
public class SchedulingConfiguration {

  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }
}
