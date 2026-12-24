package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupportRule;
import java.util.List;

public class WordHelp {

  private final FrameCatalog frameCatalog;
  private final WordSupportRule supportRule;
  private final FrameSupport frameSupport;

  public WordHelp(
      StoredLearner learner,
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      FrameCatalog frameCatalog) {
    this.frameCatalog = frameCatalog;
    this.supportRule = learner.buildSupportRule(bandCatalog);
    this.frameSupport = new FrameSupport(lessonCatalog, supportRule);
  }

  public WordSupport chooseSupport(LessonWord word, Lesson lesson) {
    return supportRule.chooseSupport(word, lesson);
  }

  public List<FrameSpan> readAnchorFrame(LessonWord word) {
    return readFrame(word, word.anchorFrame().frame(), (wordId, _) -> wordId.equals(word.id()));
  }

  public List<FrameSpan> readFrame(LessonWord word, String frame, Withholding withholding) {
    List<FrameToken> tokens = frameCatalog.findTokensOrWholeFrame(word.id(), frame);
    return frameSupport.buildSpans(tokens, withholding);
  }
}
