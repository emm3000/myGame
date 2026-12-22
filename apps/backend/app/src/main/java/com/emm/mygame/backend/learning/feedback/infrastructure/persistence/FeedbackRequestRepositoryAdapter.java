package com.emm.mygame.backend.learning.feedback.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.feedback.domain.CorrectedSentence;
import com.emm.mygame.backend.learning.feedback.domain.CountedRequest;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackAnswer;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackEnd;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackFailure;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequest;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequestRepository;
import com.emm.mygame.backend.learning.feedback.domain.NaturalSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;
import com.emm.mygame.backend.learning.feedback.domain.UnclearSentence;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class FeedbackRequestRepositoryAdapter implements FeedbackRequestRepository {

  private final FeedbackRequestJpaRepository requests;

  FeedbackRequestRepositoryAdapter(FeedbackRequestJpaRepository requests) {
    this.requests = requests;
  }

  @Override
  public Optional<SentenceFeedback> findAnswer(String reading) {
    return requests
        .findFirstByReadingAndKindIsNotNullOrderByAskedAt(reading)
        .map(FeedbackRequestEntity::feedback);
  }

  @Override
  public List<CountedRequest> requestsAfter(Instant since) {
    return requests.findByAskedAtAfter(since).stream()
        .map(row -> new CountedRequest(new PlayerId(row.playerId()), row.askedAt()))
        .toList();
  }

  @Override
  @Transactional
  public void record(FeedbackRequest request) {
    requests.add(
        request.id(),
        request.playerId().value(),
        request.wordId(),
        request.sentence().text(),
        request.sentence().reading(),
        request.askedAt().truncatedTo(ChronoUnit.MILLIS));
  }

  @Override
  @Transactional
  public void recordEnd(UUID requestId, FeedbackEnd end) {
    switch (end) {
      case FeedbackFailure failure -> requests.storeFailure(requestId, failure.name());
      case FeedbackAnswer answer -> {
        switch (answer.feedback()) {
          case NaturalSentence _ -> storeAnswer(requestId, answer, "natural", null);
          case CorrectedSentence corrected ->
              storeAnswer(requestId, answer, "corrected", corrected.correction());
          case UnclearSentence _ -> storeAnswer(requestId, answer, "unclear", null);
        }
      }
    }
  }

  private void storeAnswer(UUID requestId, FeedbackAnswer answer, String kind, String correction) {
    requests.storeAnswer(
        requestId,
        kind,
        correction,
        answer.modelId(),
        answer.promptId(),
        answer.servedModel(),
        answer.promptTokens(),
        answer.cachedTokens(),
        answer.completionTokens());
  }
}
