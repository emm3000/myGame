package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.retention.domain.LessonRetentionProgress;

record RetainedWordsResponse(int count, int total) {

  static RetainedWordsResponse of(LessonRetentionProgress progress) {
    return new RetainedWordsResponse(progress.retainedWordCount(), progress.heldWordCount());
  }
}
