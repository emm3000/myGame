package com.emm.mygame.backend.learning.words.infrastructure.http;

import com.emm.mygame.backend.learning.words.domain.WordToWorkOn;

record WordToWorkOnResponse(String wordId, int missed, int of) {

  static WordToWorkOnResponse from(WordToWorkOn word) {
    return new WordToWorkOnResponse(word.wordId(), word.missCount(), word.reviewCount());
  }
}
