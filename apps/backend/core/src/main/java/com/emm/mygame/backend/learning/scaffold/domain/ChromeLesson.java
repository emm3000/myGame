package com.emm.mygame.backend.learning.scaffold.domain;

import java.util.List;

public record ChromeLesson(String id, List<String> wordIds) {

  public ChromeLesson {
    wordIds = List.copyOf(wordIds);
  }
}
