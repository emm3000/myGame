package com.emm.mygame.backend.platform.infrastructure.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ClockConfigurationTest {

  @Test
  void the_clock_reads_whole_milliseconds_as_hono_does() {
    Clock clock = new ClockConfiguration().clock();

    assertThat(Stream.generate(clock::instant).limit(100))
        .allSatisfy(now -> assertThat(now).isEqualTo(now.truncatedTo(ChronoUnit.MILLIS)));
  }
}
