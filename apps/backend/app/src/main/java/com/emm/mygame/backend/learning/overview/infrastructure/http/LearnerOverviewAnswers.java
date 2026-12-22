package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.curriculum.domain.BandProgressCounter;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.guidance.domain.LearnerGuidance;
import com.emm.mygame.backend.learning.overview.domain.LearnerLessons;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.retention.domain.LessonRetentionProgress;
import com.emm.mygame.backend.learning.retention.domain.WordRetention;
import com.emm.mygame.backend.learning.reviews.domain.ReviewCalendar;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import com.emm.mygame.backend.learning.scaffold.domain.ChromePhase;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeProgress;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.stereotype.Component;

@Component
@RegisterReflectionForBinding({
  ReviewsStepResponse.class,
  LessonToStudyStepResponse.class,
  CaughtUpStepResponse.class
})
public class LearnerOverviewAnswers {

  private final LearnerLessons learnerLessons;
  private final LearnerGuidance guidance;
  private final BandProgressCounter bandProgress;
  private final ReviewCalendar reviewCalendar;
  private final LessonCatalog lessonCatalog;
  private final ChromeLessons chromeLessons;

  LearnerOverviewAnswers(
      LearnerLessons learnerLessons,
      LearnerGuidance guidance,
      BandProgressCounter bandProgress,
      ReviewCalendar reviewCalendar,
      LessonCatalog lessonCatalog,
      ChromeLessons chromeLessons) {
    this.learnerLessons = learnerLessons;
    this.guidance = guidance;
    this.bandProgress = bandProgress;
    this.reviewCalendar = reviewCalendar;
    this.lessonCatalog = lessonCatalog;
    this.chromeLessons = chromeLessons;
  }

  public LearnerOverviewResponse buildOverview(LearnerSnapshot snapshot) {
    StoredLearner learner = snapshot.learner();
    var retention = new WordRetention(learner.cards());
    return new LearnerOverviewResponse(
        readLessons(snapshot),
        findOpenTexts(snapshot),
        countBandWords(learner),
        measureLearning(learner),
        retention.stableWordCount(),
        retention.retainedWordCount(),
        NextStepResponse.of(guidance.chooseNextStep(snapshot)),
        findChromePhase(learner).name().toLowerCase(Locale.ROOT),
        learner.scaffold().name().toLowerCase(Locale.ROOT),
        learner.scaffoldVersion(),
        reviewCalendar
            .nextDueAfter(learner.cards(), snapshot.readAt())
            .map(WireInstant::toText)
            .orElse(null),
        WireInstant.toText(snapshot.readAt()));
  }

  private List<LearnerLessonResponse> readLessons(LearnerSnapshot snapshot) {
    return learnerLessons.readLessons(snapshot).stream().map(LearnerLessonResponse::of).toList();
  }

  private List<TextTitleResponse> findOpenTexts(LearnerSnapshot snapshot) {
    return guidance.findOpenTexts(snapshot).newestFirst().stream()
        .map(TextTitleResponse::of)
        .toList();
  }

  private List<BandLineResponse> countBandWords(StoredLearner learner) {
    return bandProgress.countHeldWords(learner.bandStarts(), learner.cards()).stream()
        .map(BandLineResponse::of)
        .toList();
  }

  private LearningResponse measureLearning(StoredLearner learner) {
    return new LearningResponse(
        LessonRetentionProgress.measureFirstUnretainedLesson(
                lessonCatalog.lessons(), Set.copyOf(learner.retainedLessonIds()), learner.cards())
            .map(RetainedWordsResponse::of)
            .orElse(null));
  }

  private ChromePhase findChromePhase(StoredLearner learner) {
    var progress =
        new ChromeProgress(learner.heldWordIds(), Set.copyOf(learner.retainedLessonIds()));
    return chromeLessons.choosePhase(learner.scaffold(), progress);
  }
}
