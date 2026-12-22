package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.platform.domain.TextHash;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

record DayOrder(Instant dayStart) {

  private static final Comparator<HashedCard> BY_HASH_THEN_WORD =
      Comparator.comparing(HashedCard::hash).thenComparing(hashed -> hashed.held().wordId());

  static DayOrder at(Instant readAt) {
    return new DayOrder(readAt.truncatedTo(ChronoUnit.DAYS));
  }

  List<HeldCard> sort(List<HeldCard> cards) {
    return cards.stream()
        .map(held -> new HashedCard(held, TextHash.of(held.wordId(), dayStart)))
        .sorted(BY_HASH_THEN_WORD)
        .map(HashedCard::held)
        .toList();
  }

  private record HashedCard(HeldCard held, TextHash hash) {}
}
