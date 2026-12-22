package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.LessonNotFoundException;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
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

  public LessonReading readLesson(String lessonId, LearnerSnapshot snapshot) {
    Lesson lesson = lessonCatalog.findLesson(lessonId).orElseThrow(LessonNotFoundException::new);
    StoredLearner learner = snapshot.learner();
    Set<String> keptWordIds = keptWordRule.chooseKeptWordIds(learner.cards(), snapshot.readAt());
    var wordHelp = new WordHelp(learner, lessonCatalog, bandCatalog, frameCatalog);
    List<ReadableWord> shown =
        lesson.words().stream()
            .filter(word -> !keptWordIds.contains(word.id()))
            .map(word -> readWord(word, lesson, wordHelp))
            .toList();
    return new LessonReading(lessonId, shown, lesson.words().size() - shown.size());
  }

  private static ReadableWord readWord(LessonWord word, Lesson lesson, WordHelp wordHelp) {
    return new ReadableWord(
        word.id(),
        word.acceptedForms().getFirst(),
        wordHelp.chooseSupport(word, lesson),
        wordHelp.readAnchorFrame(word));
  }
}
