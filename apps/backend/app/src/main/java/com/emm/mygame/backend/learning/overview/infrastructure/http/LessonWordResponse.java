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
      case KeptWord kept -> describe(kept, null, null);
      case ShownWord shown -> describe(shown, shown.word(), null);
      case UnreviewedWord unreviewed ->
          describe(unreviewed, unreviewed.word(), WordReadingResponse.of(unreviewed));
    };
  }

  private static LessonWordResponse describe(
      LearnerWord learnerWord, String word, WordReadingResponse reading) {
    return new LessonWordResponse(
        learnerWord.wordId(),
        word,
        nameStanding(learnerWord.standing()),
        reading,
        WordSupportResponse.of(learnerWord.support()));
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
