package com.emm.mygame.backend.learning.guidance.domain;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.PlacedOutBands;
import com.emm.mygame.backend.learning.curriculum.domain.Stage;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.frames.domain.OpenTexts;
import com.emm.mygame.backend.learning.frames.domain.TextCatalog;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.reviews.domain.DueCards;
import com.emm.mygame.backend.learning.reviews.domain.ReviewCalendar;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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

  public LearnerNextStep nextStepOf(LearnerSnapshot snapshot) {
    StoredLearner learner = snapshot.learner();
    List<Lesson> curriculum = lessonCatalog.lessons();
    Set<String> heldWordIds =
        learner.cards().stream().map(HeldCard::wordId).collect(Collectors.toUnmodifiableSet());
    PlacedOutBands placedOutBands = PlacedOutBands.of(learner.placementScores());
    UnfinishedLessons unfinishedLessons =
        UnfinishedLessons.of(curriculum, heldWordIds, placedOutBands, bandCatalog);

    DueCards dueCards = reviewCalendar.dueCardsAt(learner.cards(), snapshot.readAt());
    if (!dueCards.isEmpty()) {
      return new ReviewsDue(dueCards, dueCards.readFirstLessonIds(curriculum), unfinishedLessons);
    }

    Stage stage = Stage.of(curriculum, heldWordIds, placedOutBands, bandCatalog);
    OpenTexts openTexts = OpenTexts.of(textCatalog.texts(), stage);
    return unfinishedLessons
        .firstId()
        .<LearnerNextStep>map(lessonId -> new LessonToStudy(lessonId, openTexts))
        .orElseGet(() -> new CaughtUp(openTexts));
  }
}
