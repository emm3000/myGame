package com.emm.mygame.backend.learning.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

public class InMemoryCardRepository implements CardRepository {

  private final Map<PlayerId, SortedMap<String, HeldCard>> cards = new HashMap<>();

  @Override
  public List<HeldCard> findCards(PlayerId playerId) {
    return List.copyOf(cards.getOrDefault(playerId, new TreeMap<>()).values());
  }

  @Override
  public void saveAll(PlayerId playerId, List<HeldCard> held) {
    if (held.stream().map(HeldCard::wordId).distinct().count() < held.size()) {
      throw new IllegalArgumentException("a save names each word once");
    }
    SortedMap<String, HeldCard> stored = cards.computeIfAbsent(playerId, _ -> new TreeMap<>());
    held.forEach(one -> stored.put(one.wordId(), new HeldCard(one.wordId(), cut(one.card()))));
  }

  private static MemoryCard cut(MemoryCard card) {
    Instant enteredAt = card.enteredAt().truncatedTo(ChronoUnit.MILLIS);
    return switch (card) {
      case EnteredCard _ -> new EnteredCard(enteredAt);
      case CardOnStep onStep ->
          new CardOnStep(
              enteredAt, onStep.phase(), onStep.step(), cut(onStep.memory()), onStep.isRetained());
      case CardInReview inReview ->
          new CardInReview(enteredAt, cut(inReview.memory()), inReview.isRetained());
    };
  }

  private static RecalledMemory cut(RecalledMemory memory) {
    return new RecalledMemory(
        memory.stability(),
        memory.difficulty(),
        memory.lastReviewAt().truncatedTo(ChronoUnit.MILLIS),
        memory.lastRating());
  }
}
