package com.emm.mygame.backend.learning.lessons.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.WordHelp;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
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
    StoredLearner learner = snapshot.learner();
    Set<String> keptWordIds = keptWordRule.chooseKeptWordIds(learner.cards(), snapshot.readAt());
    var wordHelp = new WordHelp(learner, lessonCatalog, bandCatalog, frameCatalog);
    var reader = new LearnerLessonReader(learner, keptWordIds, wordHelp);
    return lessonCatalog.lessons().stream().map(reader::readLesson).toList();
  }
}
