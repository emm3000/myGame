package com.emm.mygame.backend.platform.infrastructure.http;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;

public final class WireInstant {

  private static final DateTimeFormatter WITH_MILLISECONDS =
      new DateTimeFormatterBuilder().appendInstant(3).toFormatter();

  private WireInstant() {}

  public static String textOf(Instant instant) {
    return WITH_MILLISECONDS.format(instant);
  }
}
