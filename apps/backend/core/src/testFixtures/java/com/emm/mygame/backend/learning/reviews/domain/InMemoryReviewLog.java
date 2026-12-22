package com.emm.mygame.backend.learning.reviews.domain;

import java.util.ArrayList;
import java.util.List;

public class InMemoryReviewLog implements ReviewLog {

  private final List<ReviewLogEntry> entries = new ArrayList<>();

  @Override
  public void append(ReviewLogEntry entry) {
    entries.add(entry);
  }

  public List<ReviewLogEntry> entries() {
    return List.copyOf(entries);
  }
}
