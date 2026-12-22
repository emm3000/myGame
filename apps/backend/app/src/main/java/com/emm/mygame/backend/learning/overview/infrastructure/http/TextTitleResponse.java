package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.frames.domain.Text;

record TextTitleResponse(String id, String title, String fromLessonId) {

  static TextTitleResponse of(Text text) {
    return new TextTitleResponse(text.id(), text.title(), text.fromLessonId());
  }
}
