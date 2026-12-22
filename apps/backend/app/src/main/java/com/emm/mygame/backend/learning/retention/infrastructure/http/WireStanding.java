package com.emm.mygame.backend.learning.retention.infrastructure.http;

import com.emm.mygame.backend.learning.retention.domain.WordStanding;

public final class WireStanding {

  private WireStanding() {}

  public static String toText(WordStanding standing) {
    return switch (standing) {
      case NOT_STARTED -> "notStarted";
      case RECOGNIZE -> "recognize";
      case RECALL -> "recall";
      case HOLD -> "hold";
      case RETAINED -> "retained";
    };
  }
}
