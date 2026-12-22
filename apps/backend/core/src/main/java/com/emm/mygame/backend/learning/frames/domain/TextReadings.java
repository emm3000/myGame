package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import com.emm.mygame.backend.learning.domain.TextNotFoundException;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupportRule;
import java.util.List;

public class TextReadings {

  private final LessonCatalog lessonCatalog;
  private final BandCatalog bandCatalog;
  private final TextCatalog textCatalog;

  public TextReadings(
      LessonCatalog lessonCatalog, BandCatalog bandCatalog, TextCatalog textCatalog) {
    this.lessonCatalog = lessonCatalog;
    this.bandCatalog = bandCatalog;
    this.textCatalog = textCatalog;
  }

  public TextReading readText(String textId, LearnerSnapshot snapshot) {
    StoredLearner learner = snapshot.learner();
    PlacedOutBands placedOutBands = PlacedOutBands.of(learner.placementScores());
    Stage stage =
        Stage.of(lessonCatalog.lessons(), learner.heldWordIds(), placedOutBands, bandCatalog);
    Text text =
        OpenTexts.of(textCatalog.texts(), stage)
            .find(textId)
            .orElseThrow(TextNotFoundException::new);
    var supportRule =
        new WordSupportRule(
            learner.cards(),
            lesson -> placedOutBands.cover(lesson, bandCatalog),
            learner.scaffold());
    return readSentences(text, new FrameSupport(lessonCatalog, supportRule));
  }

  private TextReading readSentences(Text text, FrameSupport frameSupport) {
    List<List<FrameSpan>> sentences =
        text.sentences().stream()
            .map(sentence -> textCatalog.findTokensOrWholeSentence(text.id(), sentence))
            .map(tokens -> frameSupport.buildSpans(tokens, (_, _) -> false))
            .toList();
    return new TextReading(text.id(), text.title(), sentences);
  }
}
