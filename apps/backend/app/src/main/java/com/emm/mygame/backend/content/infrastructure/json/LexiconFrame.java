package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;

record LexiconFrame(
    String frame, String gappedFrame, String fromLessonId, List<String> noCardSense) {

  LexiconFrame {
    RequiredText.require("frame", frame);
    RequiredText.require("gappedFrame", gappedFrame);
    if ("".equals(fromLessonId)) {
      throw new IllegalArgumentException("fromLessonId is blank");
    }
    noCardSense = noCardSense == null ? List.of() : lowercaseWordsOf(noCardSense);
  }

  boolean namesLesson() {
    return fromLessonId != null;
  }

  private static List<String> lowercaseWordsOf(List<String> noCardSense) {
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
