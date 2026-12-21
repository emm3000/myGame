package com.emm.mygame.backend.platform.domain;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ChoiceIds {

  private ChoiceIds() {}

  public static List<String> of(List<TextHash> hashes) {
    Set<TextHash> taken = new LinkedHashSet<>();
    for (TextHash hash : hashes) {
      TextHash candidate = hash;
      while (!taken.add(candidate)) {
        candidate = candidate.mixed();
      }
    }
    return taken.stream().map(TextHash::toHex).toList();
  }
}
