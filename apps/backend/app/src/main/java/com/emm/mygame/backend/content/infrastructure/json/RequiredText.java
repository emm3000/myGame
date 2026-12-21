package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;

final class RequiredText {

  private RequiredText() {}

  static void require(String field, String text) {
    if (text == null) {
      throw new IllegalArgumentException(field + " is missing");
    }
    if (text.isEmpty()) {
      throw new IllegalArgumentException(field + " is blank");
    }
  }

  static List<String> copyOf(String field, List<String> texts) {
    if (texts == null) {
      throw new IllegalArgumentException(field + " is missing");
    }
    if (texts.contains("")) {
      throw new IllegalArgumentException(field + " holds a blank text");
    }
    return List.copyOf(texts);
  }
}
