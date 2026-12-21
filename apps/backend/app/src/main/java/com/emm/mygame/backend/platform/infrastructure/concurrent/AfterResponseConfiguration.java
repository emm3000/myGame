package com.emm.mygame.backend.platform.infrastructure.concurrent;

import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AfterResponseConfiguration {

  private static final Duration DRAIN_BOUND = Duration.ofSeconds(10);

  @Bean
  AfterResponse afterResponse() {
    return new AfterResponse(DRAIN_BOUND);
  }
}
