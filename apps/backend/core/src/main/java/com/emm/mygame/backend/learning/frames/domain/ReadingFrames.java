package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import java.util.List;

public class ReadingFrames {

  private final FrameCatalog frameCatalog;
  private final FrameSupport frameSupport;

  public ReadingFrames(FrameCatalog frameCatalog, FrameSupport frameSupport) {
    this.frameCatalog = frameCatalog;
    this.frameSupport = frameSupport;
  }

  public List<FrameSpan> readAnchorFrame(LessonWord word) {
    List<FrameToken> tokens =
        frameCatalog.tokensOrWholeFrameOf(word.id(), word.anchorFrame().frame());
    return frameSupport.spansOf(tokens, (wordId, _) -> wordId.equals(word.id()));
  }
}
