package com.emm.mygame.backend.learning.feedback.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryFeedbackRequestRepository implements FeedbackRequestRepository {

  private final List<FeedbackRequest> requests = new ArrayList<>();
  private final Map<UUID, FeedbackEnd> ends = new HashMap<>();

  @Override
  public Optional<SentenceFeedback> findAnswer(String reading) {
    return requests.stream()
        .filter(request -> request.sentence().reading().equals(reading))
        .sorted(Comparator.comparing(FeedbackRequest::askedAt))
        .map(request -> ends.get(request.id()))
        .filter(FeedbackAnswer.class::isInstance)
        .map(FeedbackAnswer.class::cast)
        .map(FeedbackAnswer::feedback)
        .findFirst();
  }

  @Override
  public List<CountedRequest> requestsAfter(Instant since) {
    return requests.stream()
        .filter(request -> request.askedAt().isAfter(since))
        .map(request -> new CountedRequest(request.playerId(), request.askedAt()))
        .toList();
  }

  @Override
  public void record(FeedbackRequest request) {
    requests.add(request);
  }

  @Override
  public void recordEnd(UUID requestId, FeedbackEnd end) {
    if (requests.stream().anyMatch(request -> request.id().equals(requestId))) {
      ends.putIfAbsent(requestId, end);
    }
  }
}
