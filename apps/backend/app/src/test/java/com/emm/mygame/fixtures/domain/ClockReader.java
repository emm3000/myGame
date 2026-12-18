package com.emm.mygame.fixtures.domain;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

public class ClockReader {

  public List<Object> readings() {
    return List.of(
        Instant.now(),
        LocalDate.now(ZoneOffset.UTC),
        LocalDateTime.now(ZoneOffset.UTC),
        LocalTime.now(),
        ZonedDateTime.now(),
        OffsetDateTime.now(),
        System.currentTimeMillis(),
        System.nanoTime(),
        Clock.systemUTC(),
        Clock.systemDefaultZone(),
        Clock.system(ZoneOffset.UTC));
  }
}
