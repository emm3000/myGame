package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.frames.infrastructure.http.WordSupportResponse;
import com.emm.mygame.backend.learning.overview.domain.KeptWord;
import com.emm.mygame.backend.learning.overview.domain.LearnerWord;
import com.emm.mygame.backend.learning.overview.domain.ShownWord;
import com.emm.mygame.backend.learning.overview.domain.UnreviewedWord;
import com.emm.mygame.backend.learning.retention.infrastructure.http.WireStanding;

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
              WireStanding.toText(kept.standing()),
              null,
              WordSupportResponse.of(kept.support()));
      case ShownWord shown ->
          new LessonWordResponse(
              shown.wordId(),
              shown.word(),
              WireStanding.toText(shown.standing()),
              null,
              WordSupportResponse.of(shown.support()));
      case UnreviewedWord unreviewed ->
          new LessonWordResponse(
              unreviewed.wordId(),
              unreviewed.word(),
              WireStanding.toText(unreviewed.standing()),
              WordReadingResponse.of(unreviewed),
              WordSupportResponse.of(unreviewed.support()));
    };
  }
}
