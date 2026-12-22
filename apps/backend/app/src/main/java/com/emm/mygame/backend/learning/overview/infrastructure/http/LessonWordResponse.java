package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.frames.infrastructure.http.WordSupportResponse;
import com.emm.mygame.backend.learning.overview.domain.KeptWord;
import com.emm.mygame.backend.learning.overview.domain.LearnerWord;
import com.emm.mygame.backend.learning.overview.domain.ShownWord;
import com.emm.mygame.backend.learning.overview.domain.UnreviewedWord;
import com.emm.mygame.backend.learning.retention.domain.WordStanding;

record LessonWordResponse(
    String wordId,
    String word,
    String standing,
    WordReadingResponse reading,
    WordSupportResponse support) {

  static LessonWordResponse of(LearnerWord learnerWord) {
    return switch (learnerWord) {
      case KeptWord kept ->
          new LessonWordResponse(
              kept.wordId(),
              null,
              nameStanding(kept.standing()),
              null,
              WordSupportResponse.of(kept.support()));
      case ShownWord shown ->
          new LessonWordResponse(
              shown.wordId(),
              shown.word(),
              nameStanding(shown.standing()),
              null,
              WordSupportResponse.of(shown.support()));
      case UnreviewedWord unreviewed ->
          new LessonWordResponse(
              unreviewed.wordId(),
              unreviewed.word(),
              nameStanding(unreviewed.standing()),
              WordReadingResponse.of(unreviewed),
              WordSupportResponse.of(unreviewed.support()));
    };
  }

  private static String nameStanding(WordStanding standing) {
    return switch (standing) {
      case NOT_STARTED -> "notStarted";
      case RECOGNIZE -> "recognize";
      case RECALL -> "recall";
      case HOLD -> "hold";
      case RETAINED -> "retained";
    };
  }
}
