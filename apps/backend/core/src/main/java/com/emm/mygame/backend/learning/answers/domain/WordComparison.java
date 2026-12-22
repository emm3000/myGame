package com.emm.mygame.backend.learning.answers.domain;

import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import java.util.Optional;
import java.util.stream.Stream;

public record WordComparison(String word, SentenceComparison sentence) {

  public static WordComparison of(LessonWord word, String frame, String typed) {
    return new WordComparison(word.acceptedForms().getFirst(), SentenceComparison.of(frame, typed));
  }

  public static Optional<String> comparedFrameOf(LessonWord word, String shownFrame) {
    return Stream.concat(
            Stream.of(word.anchorFrame()), word.laterFrames().stream().map(LaterFrame::wordFrame))
        .filter(wordFrame -> wordFrame.gappedFrame().equals(shownFrame))
        .map(WordFrame::frame)
        .findFirst();
  }
}
