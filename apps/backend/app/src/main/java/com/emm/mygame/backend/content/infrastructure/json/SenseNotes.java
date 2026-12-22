package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;
import java.util.Map;

final class SenseNotes {

  private SenseNotes() {}

  static Map<String, String> homographsOrNone(Map<String, String> homographs) {
    if (homographs == null) {
      return Map.of();
    }
    if (homographs.containsKey("") || homographs.containsValue("")) {
      throw new IllegalArgumentException("homographs holds a blank text");
    }
    return Map.copyOf(homographs);
  }

  static List<String> noCardSenseOrNone(List<String> noCardSense) {
    if (noCardSense == null) {
      return List.of();
    }
    if (noCardSense.isEmpty()) {
      throw new IllegalArgumentException("noCardSense is empty");
    }
    for (String word : noCardSense) {
      if (!word.matches("[a-z]+")) {
        throw new IllegalArgumentException(
            "noCardSense holds \"%s\", not one lowercase word".formatted(word));
      }
    }
    return List.copyOf(noCardSense);
  }
}
