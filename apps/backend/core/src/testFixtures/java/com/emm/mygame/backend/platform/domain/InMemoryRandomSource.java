package com.emm.mygame.backend.platform.domain;

import java.util.List;

public class InMemoryRandomSource implements RandomSource {

  @Override
  public <T> List<T> sampleOf(List<T> items, int count) {
    if (count > items.size()) {
      throw new IllegalArgumentException(
          "Cannot sample " + count + " of " + items.size() + " items");
    }
    return List.copyOf(items.subList(0, count));
  }
}
