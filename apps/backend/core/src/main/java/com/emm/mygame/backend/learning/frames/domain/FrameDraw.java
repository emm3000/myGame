package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.ReviewFormat;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.platform.domain.TextHash;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record FrameDraw(Stage stage) {

  public String chooseShownFrame(LessonWord word, MemoryCard card) {
    return switch (ReviewFormat.of(card)) {
      case RECOGNITION -> word.anchorFrame().frame();
      case RECALL, SENTENCE -> chooseRecallFrame(word, card).gappedFrame();
    };
  }

  WordFrame chooseRecallFrame(LessonWord word, MemoryCard card) {
    TextHash wordHash = TextHash.of(word.id(), card.keyInstant());
    List<LaterFrame> laterFrames = word.laterFrames();
    return IntStream.range(0, laterFrames.size())
        .filter(index -> isReached(laterFrames.get(index)))
        .boxed()
        .min(Comparator.comparing(index -> wordHash.mixedWith(index + 1)))
        .map(index -> laterFrames.get(index).wordFrame())
        .orElse(word.anchorFrame());
  }

  List<WordFrame> chooseFramesToRead(LessonWord word, MemoryCard card) {
    WordFrame recalled = chooseRecallFrame(word, card);
    Stream<WordFrame> laterFrames =
        word.laterFrames().stream()
            .filter(this::isReached)
            .map(LaterFrame::wordFrame)
            .filter(frame -> !isSameEntry(frame, recalled));
    return Stream.concat(Stream.of(word.anchorFrame()), laterFrames).toList();
  }

  private static boolean isSameEntry(WordFrame frame, WordFrame recalled) {
    return frame == recalled;
  }

  private boolean isReached(LaterFrame laterFrame) {
    return stage.lessonIds().contains(laterFrame.fromLessonId());
  }
}
