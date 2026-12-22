package com.emm.mygame.backend.learning.reviews.application.serveduereviews;

import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.overview.domain.LearnerReader;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.prompts.domain.DueReviewShowing;
import com.emm.mygame.backend.learning.reviews.domain.DueCards;
import com.emm.mygame.backend.learning.reviews.domain.ReviewCalendar;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServeDueReviews {

  private final PlayerRepository players;
  private final LearnerReader learners;
  private final ReviewCalendar calendar;
  private final DueReviewShowing showing;
  private final LessonCatalog lessons;
  private final Clock clock;

  public ServeDueReviews(
      PlayerRepository players,
      LearnerReader learners,
      ReviewCalendar calendar,
      DueReviewShowing showing,
      LessonCatalog lessons,
      Clock clock) {
    this.players = players;
    this.learners = learners;
    this.calendar = calendar;
    this.showing = showing;
    this.lessons = lessons;
    this.clock = clock;
  }

  @Transactional
  public DueReviews execute(ServeDueReviewsCommand command) {
    players.lock(command.playerId());
    Instant now = clock.instant();
    StoredLearner learner = learners.find(command.playerId()).orElseThrow();
    DueCards dueCards = calendar.dueCardsAt(learner.cards(), now);
    return new DueReviews(
        showing.show(command.playerId(), learner, dueCards),
        dueCards.readFirstLessonIds(lessons.lessons()),
        calendar.nextDueAfter(learner.cards(), now).orElse(null),
        now);
  }
}
