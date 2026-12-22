package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameSupport;
import com.emm.mygame.backend.learning.frames.domain.ReadingFrames;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupportRule;
import java.util.List;
import java.util.Set;

public class LearnerLessons {

  private final LessonCatalog lessonCatalog;
  private final BandCatalog bandCatalog;
  private final FrameCatalog frameCatalog;
  private final KeptWordRule keptWordRule;

  public LearnerLessons(
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      FrameCatalog frameCatalog,
      KeptWordRule keptWordRule) {
    this.lessonCatalog = lessonCatalog;
    this.bandCatalog = bandCatalog;
    this.frameCatalog = frameCatalog;
    this.keptWordRule = keptWordRule;
  }

  public List<LearnerLesson> readLessons(LearnerSnapshot snapshot) {
    LearnerWords words = gatherWords(snapshot);
    Set<String> retainedLessonIds = Set.copyOf(snapshot.learner().retainedLessonIds());
    return lessonCatalog.lessons().stream()
        .map(lesson -> readLesson(lesson, retainedLessonIds.contains(lesson.id()), words))
        .toList();
  }

  private LearnerWords gatherWords(LearnerSnapshot snapshot) {
    StoredLearner learner = snapshot.learner();
    PlacedOutBands placedOutBands = PlacedOutBands.of(learner.placementScores());
    var supportRule =
        new WordSupportRule(
            learner.cards(),
            lesson -> placedOutBands.cover(lesson, bandCatalog),
            learner.scaffold());
    return new LearnerWords(
        learner.cards(),
        keptWordRule.keptWordIdsOf(learner.cards(), snapshot.readAt()),
        supportRule,
        new ReadingFrames(frameCatalog, new FrameSupport(lessonCatalog, supportRule)));
  }

  private static LearnerLesson readLesson(Lesson lesson, boolean isRetained, LearnerWords words) {
    return new LearnerLesson(
        lesson,
        words.isStudied(lesson),
        isRetained,
        lesson.words().stream().map(word -> words.readWord(word, lesson)).toList(),
        words.countEnteringWords(lesson));
  }
}
