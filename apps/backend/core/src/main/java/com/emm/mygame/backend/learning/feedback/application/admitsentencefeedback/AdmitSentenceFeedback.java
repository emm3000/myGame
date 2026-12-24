package com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback;

import com.emm.mygame.backend.account.domain.PlayerRepository;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackBudget;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequest;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequestRepository;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;
import com.emm.mygame.backend.learning.reviews.domain.UnknownWordException;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdmitSentenceFeedback {

  private final LessonCatalog lessons;
  private final PlayerRepository players;
  private final FeedbackRequestRepository requests;
  private final FeedbackBudget budget;
  private final Clock clock;

  public AdmitSentenceFeedback(
      LessonCatalog lessons,
      PlayerRepository players,
      FeedbackRequestRepository requests,
      FeedbackBudget budget,
      Clock clock) {
    this.lessons = lessons;
    this.players = players;
    this.requests = requests;
    this.budget = budget;
    this.clock = clock;
  }

  @Transactional
  public FeedbackAdmission execute(AdmitSentenceFeedbackCommand command) {
    if (lessons.findLessonOfWord(command.wordId()).isEmpty()) {
      throw new UnknownWordException();
    }
    Optional<SentenceFeedback> stored = requests.findAnswer(command.sentence().reading());
    if (stored.isPresent()) {
      return new StoredFeedback(stored.orElseThrow());
    }
    players.lock(command.playerId());
    Instant askedAt = clock.instant();
    budget.refuseWhenSpent(command.playerId(), requests.requestsAfter(budget.windowStart(askedAt)));
    var request =
        new FeedbackRequest(
            UUID.randomUUID(), command.playerId(), command.wordId(), command.sentence(), askedAt);
    requests.record(request);
    return new AdmittedRequest(request);
  }
}
