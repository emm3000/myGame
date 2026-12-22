package com.emm.mygame.backend.learning.feedback.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public record FeedbackBudget(int requestsPerPlayer, int requestsPerGame) {

  private static final Duration WINDOW = Duration.ofHours(24);

  public Instant windowStart(Instant now) {
    return now.minus(WINDOW);
  }

  public void refuseWhenSpent(PlayerId playerId, List<CountedRequest> gameRequests) {
    List<CountedRequest> playerRequests =
        gameRequests.stream().filter(request -> request.playerId().equals(playerId)).toList();
    Optional<Instant> nextAt =
        Stream.of(
                findNextOpening(playerRequests, requestsPerPlayer),
                findNextOpening(gameRequests, requestsPerGame))
            .flatMap(Optional::stream)
            .max(Comparator.naturalOrder());
    if (nextAt.isPresent()) {
      throw new FeedbackBudgetSpentException(nextAt.orElseThrow());
    }
  }

  private static Optional<Instant> findNextOpening(List<CountedRequest> requests, int allowed) {
    if (requests.size() < allowed) {
      return Optional.empty();
    }
    return requests.stream()
        .map(CountedRequest::askedAt)
        .min(Comparator.naturalOrder())
        .map(oldest -> oldest.plus(WINDOW));
  }
}
