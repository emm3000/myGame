package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.frames.domain.FrameToken;
import com.emm.mygame.backend.learning.frames.domain.LinkedText;
import com.emm.mygame.backend.learning.frames.domain.PlainText;

public record SentenceSpan(String text, boolean isReadWord) {

  static SentenceSpan from(FrameToken token, String readWordId) {
    return switch (token) {
      case PlainText(String text) -> new SentenceSpan(text, false);
      case LinkedText(String text, String wordId) ->
          new SentenceSpan(text, wordId.equals(readWordId));
    };
  }
}
