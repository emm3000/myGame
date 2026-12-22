package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;

public record Text(String id, String fromLessonId, String title, List<String> sentences) {

  public Text {
    sentences = List.copyOf(sentences);
  }
}
