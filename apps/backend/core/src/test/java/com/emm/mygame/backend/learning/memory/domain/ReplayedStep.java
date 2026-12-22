package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

record ReplayedStep(
    String chainName,
    FsrsStep printed,
    MemoryCard card,
    RecalledMemory memory,
    Instant dueAt,
    double retrievability) {

  static List<ReplayedStep> of(FsrsChain chain) {
    var review = new CardReview(chain.terms());
    List<ReplayedStep> replayed = new ArrayList<>();
    MemoryCard card = new EnteredCard(chain.steps().getFirst().reviewedAt());
    for (FsrsStep printed : chain.steps()) {
      card = review.reviewed(card, printed.rating(), printed.reviewedAt());
      replayed.add(after(chain, printed, card));
    }
    return List.copyOf(replayed);
  }

  String state() {
    return switch (card) {
      case EnteredCard entered -> "learning";
      case CardOnStep onStep ->
          switch (onStep.phase()) {
            case LEARNING -> "learning";
            case RELEARNING -> "relearning";
          };
      case CardInReview inReview -> "review";
    };
  }

  Optional<Integer> step() {
    return switch (card) {
      case EnteredCard entered -> Optional.of(0);
      case CardOnStep onStep -> Optional.of(onStep.step());
      case CardInReview inReview -> Optional.empty();
    };
  }

  private static ReplayedStep after(FsrsChain chain, FsrsStep printed, MemoryCard card) {
    RecalledMemory memory = memoryOf(card);
    return new ReplayedStep(
        chain.name(),
        printed,
        card,
        memory,
        new CardSchedule(chain.terms()).computeDueInstant(card),
        new MemoryModel(chain.terms()).computeRetrievability(memory, printed.retrievabilityAt()));
  }

  private static RecalledMemory memoryOf(MemoryCard card) {
    return switch (card) {
      case EnteredCard entered -> throw new IllegalArgumentException("a replayed card is reviewed");
      case CardOnStep onStep -> onStep.memory();
      case CardInReview inReview -> inReview.memory();
    };
  }
}
