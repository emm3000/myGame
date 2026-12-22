package com.emm.mygame.backend.learning.words.infrastructure.http;

import com.emm.mygame.backend.learning.retention.infrastructure.http.WireStanding;
import com.emm.mygame.backend.learning.words.domain.LearnerWord;
import java.util.List;

record LearnerWordResponse(
    String wordId,
    String standing,
    String word,
    String meaning,
    List<SentenceSpanResponse> sentence) {

  LearnerWordResponse {
    sentence = List.copyOf(sentence);
  }

  static LearnerWordResponse from(LearnerWord learnerWord) {
    return new LearnerWordResponse(
        learnerWord.wordId(),
        WireStanding.toText(learnerWord.standing()),
        learnerWord.word(),
        learnerWord.meaning(),
        learnerWord.sentence().stream().map(SentenceSpanResponse::from).toList());
  }
}
