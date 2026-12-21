package com.emm.mygame.backend.platform.infrastructure.security;

import com.emm.mygame.backend.platform.domain.RandomSource;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class SecureRandomSource implements RandomSource {

  private final SecureRandom random = new SecureRandom();

  @Override
  public <T> List<T> sampleOf(List<T> items, int count) {
    if (count > items.size()) {
      throw new IllegalArgumentException(
          "Cannot sample " + count + " of " + items.size() + " items");
    }
    List<T> shuffled = new ArrayList<>(items);
    Collections.shuffle(shuffled, random);
    return List.copyOf(shuffled.subList(0, count));
  }
}
