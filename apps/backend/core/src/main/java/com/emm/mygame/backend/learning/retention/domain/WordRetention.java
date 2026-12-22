package com.emm.mygame.backend.learning.retention.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class WordRetention {

  private final Map<String, CardRetention> cardsByWordId;

  public WordRetention(List<HeldCard> cards) {
    cardsByWordId =
        cards.stream()
            .collect(
                Collectors.toUnmodifiableMap(
                    HeldCard::wordId, held -> new CardRetention(held.card())));
  }

  public WordStanding findStanding(String wordId) {
    CardRetention card = cardsByWordId.get(wordId);
    return card == null ? WordStanding.NOT_STARTED : card.standing();
  }

  public int stableWordCount() {
    return (int) cardsByWordId.values().stream().filter(CardRetention::isStable).count();
  }

  public int retainedWordCount() {
    return (int) cardsByWordId.values().stream().filter(CardRetention::isRetained).count();
  }

  public boolean isLessonRetained(List<String> lessonWordIds) {
    List<CardRetention> held =
        lessonWordIds.stream().map(cardsByWordId::get).filter(Objects::nonNull).toList();
    return !held.isEmpty() && held.stream().allMatch(CardRetention::isRetained);
  }
}
