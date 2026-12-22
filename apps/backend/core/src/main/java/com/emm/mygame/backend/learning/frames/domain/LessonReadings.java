package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.domain.LessonNotFoundException;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupportRule;
import java.util.List;
import java.util.Set;

public class LessonReadings {

  private final LessonCatalog lessonCatalog;
  private final BandCatalog bandCatalog;
  private final FrameCatalog frameCatalog;
  private final KeptWordRule keptWordRule;

  public LessonReadings(
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      FrameCatalog frameCatalog,
      KeptWordRule keptWordRule) {
    this.lessonCatalog = lessonCatalog;
    this.bandCatalog = bandCatalog;
    this.frameCatalog = frameCatalog;
    this.keptWordRule = keptWordRule;
  }

  public LessonReading readingOf(String lessonId, LearnerSnapshot snapshot) {
    Lesson lesson = lessonCatalog.lessonOf(lessonId).orElseThrow(LessonNotFoundException::new);
    StoredLearner learner = snapshot.learner();
    Set<String> keptWordIds = keptWordRule.keptWordIdsOf(learner.cards(), snapshot.readAt());
    WordSupportRule supportRule = supportRuleOf(learner);
    var readingFrames =
        new ReadingFrames(frameCatalog, new FrameSupport(lessonCatalog, supportRule));
    List<ReadableWord> shown =
        lesson.words().stream()
            .filter(word -> !keptWordIds.contains(word.id()))
            .map(word -> readableWordOf(word, supportRule.supportOf(word, lesson), readingFrames))
            .toList();
    return new LessonReading(lessonId, shown, lesson.words().size() - shown.size());
  }

  private WordSupportRule supportRuleOf(StoredLearner learner) {
    PlacedOutBands placedOutBands = PlacedOutBands.of(learner.placementScores());
    return new WordSupportRule(
        learner.cards(), lesson -> placedOutBands.cover(lesson, bandCatalog), learner.scaffold());
  }

  private static ReadableWord readableWordOf(
      LessonWord word, WordSupport support, ReadingFrames readingFrames) {
    return new ReadableWord(
        word.id(), word.acceptedForms().getFirst(), support, readingFrames.readAnchorFrame(word));
  }
}
