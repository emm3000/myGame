package com.emm.mygame.backend.learning.feedback.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeedbackRequestRepository {

  Optional<SentenceFeedback> findAnswer(String reading);

  List<CountedRequest> requestsAfter(Instant since);

  void record(FeedbackRequest request);

  void recordEnd(UUID requestId, FeedbackEnd end);
}
