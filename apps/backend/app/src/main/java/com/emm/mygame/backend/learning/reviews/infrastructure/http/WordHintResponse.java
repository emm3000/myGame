package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.application.requestreviewhint.WordHint;

record WordHintResponse(String firstLetter, int letterCount) {

  static WordHintResponse of(WordHint hint) {
    return new WordHintResponse(hint.firstLetter(), hint.letterCount());
  }
}
