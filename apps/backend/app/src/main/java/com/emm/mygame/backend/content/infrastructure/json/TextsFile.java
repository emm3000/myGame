package com.emm.mygame.backend.content.infrastructure.json;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.util.List;
import java.util.Map;

public record TextsFile(List<Entry> entries) {

  public record Entry(
      String id,
      String fromLessonId,
      String title,
      List<String> sentences,
      Map<String, String> homographs,
      List<String> noCardSense) {

    public Entry {
      RequiredText.require("id", id);
      RequiredText.require("fromLessonId", fromLessonId);
      RequiredText.require("title", title);
      sentences = RequiredText.copyOf("sentences", sentences);
      if (sentences.isEmpty()) {
        throw new IllegalArgumentException("a text needs a sentence");
      }
      homographs = SenseNotes.homographsOrNone(homographs);
      noCardSense = SenseNotes.noCardSenseOrNone(noCardSense);
    }
  }

  @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
  public TextsFile {
    entries = List.copyOf(entries);
    if (entries.isEmpty()) {
      throw new IllegalArgumentException("there is no text");
    }
  }
}
