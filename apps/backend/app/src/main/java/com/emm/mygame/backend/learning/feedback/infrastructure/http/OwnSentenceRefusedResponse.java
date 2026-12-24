package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import com.emm.mygame.backend.learning.feedback.domain.OwnSentenceFault;

record OwnSentenceRefusedResponse(String kind, Params params) {

  record Params(String fault) {}

  static OwnSentenceRefusedResponse from(OwnSentenceFault fault) {
    String wireFault =
        switch (fault) {
          case BLANK -> "blank";
          case TOO_LONG -> "tooLong";
          case NO_LETTER -> "noLetter";
          case NOT_LATIN -> "notLatin";
        };
    return new OwnSentenceRefusedResponse("OwnSentenceRefused", new Params(wireFault));
  }
}
