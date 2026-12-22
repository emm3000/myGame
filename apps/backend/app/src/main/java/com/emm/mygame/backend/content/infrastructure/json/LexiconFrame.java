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
    noCardSense = SenseNotes.noCardSenseOrNone(noCardSense);
  }

  boolean namesLesson() {
    return fromLessonId != null;
  }
}
