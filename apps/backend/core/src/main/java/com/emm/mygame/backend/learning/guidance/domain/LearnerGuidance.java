package com.emm.mygame.backend.learning.guidance.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import com.emm.mygame.backend.learning.frames.domain.OpenTexts;
import com.emm.mygame.backend.learning.frames.domain.TextCatalog;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.reviews.domain.DueCards;
import com.emm.mygame.backend.learning.reviews.domain.ReviewCalendar;
import java.util.List;

public class LearnerGuidance {

  private final LessonCatalog lessonCatalog;
  private final BandCatalog bandCatalog;
  private final TextCatalog textCatalog;
  private final ReviewCalendar reviewCalendar;

  public LearnerGuidance(
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      TextCatalog textCatalog,
      ReviewCalendar reviewCalendar) {
    this.lessonCatalog = lessonCatalog;
    this.bandCatalog = bandCatalog;
    this.textCatalog = textCatalog;
    this.reviewCalendar = reviewCalendar;
  }

  public OpenTexts findOpenTexts(LearnerSnapshot snapshot) {
    StoredLearner learner = snapshot.learner();
    Stage stage =
        Stage.of(
            lessonCatalog.lessons(),
            learner.heldWordIds(),
            PlacedOutBands.of(learner.placementScores()),
            bandCatalog);
    return OpenTexts.of(textCatalog.texts(), stage);
  }

  public LearnerNextStep chooseNextStep(LearnerSnapshot snapshot) {
    StoredLearner learner = snapshot.learner();
    List<Lesson> curriculum = lessonCatalog.lessons();
    PlacedOutBands placedOutBands = PlacedOutBands.of(learner.placementScores());
    UnfinishedLessons unfinishedLessons =
        UnfinishedLessons.of(curriculum, learner.heldWordIds(), placedOutBands, bandCatalog);

    DueCards dueCards = reviewCalendar.dueCardsAt(learner.cards(), snapshot.readAt());
    if (!dueCards.isEmpty()) {
      return new ReviewsDue(dueCards, dueCards.readFirstLessonIds(curriculum), unfinishedLessons);
    }

    OpenTexts openTexts = findOpenTexts(snapshot);
    return unfinishedLessons
        .firstId()
        .<LearnerNextStep>map(lessonId -> new LessonToStudy(lessonId, openTexts))
        .orElseGet(() -> new CaughtUp(openTexts));
  }
}
