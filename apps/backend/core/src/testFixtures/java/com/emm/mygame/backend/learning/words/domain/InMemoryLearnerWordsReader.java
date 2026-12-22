package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryLearnerWordsReader implements LearnerWordsReader {

  private final Map<PlayerId, Scaffold> scaffolds = new HashMap<>();
  private final Map<PlayerId, List<HeldCard>> cards = new HashMap<>();
  private final Map<PlayerId, Map<String, List<LoggedRating>>> reviews = new HashMap<>();

  public void register(PlayerId playerId, Scaffold scaffold) {
    scaffolds.put(playerId, scaffold);
  }

  public void hold(PlayerId playerId, List<HeldCard> held) {
    cards.computeIfAbsent(playerId, _ -> new ArrayList<>()).addAll(held);
  }

  public void log(PlayerId playerId, String wordId, List<LoggedRating> logged) {
    reviews
        .computeIfAbsent(playerId, _ -> new HashMap<>())
        .computeIfAbsent(wordId, _ -> new ArrayList<>())
        .addAll(logged);
  }

  @Override
  public Optional<StoredLearnerWords> find(PlayerId playerId, int reviewsPerWord) {
    return Optional.ofNullable(scaffolds.get(playerId))
        .map(scaffold -> new StoredLearnerWords(scaffold, cardsOf(playerId, reviewsPerWord)));
  }

  private List<CardWithReviews> cardsOf(PlayerId playerId, int reviewsPerWord) {
    return cards.getOrDefault(playerId, List.of()).stream()
        .sorted(Comparator.comparing(HeldCard::wordId))
        .map(held -> new CardWithReviews(held, latestOf(playerId, held.wordId(), reviewsPerWord)))
        .toList();
  }

  private List<LoggedRating> latestOf(PlayerId playerId, String wordId, int reviewsPerWord) {
    return reviews
        .getOrDefault(playerId, Map.of())
        .getOrDefault(wordId, List.of())
        .reversed()
        .stream()
        .sorted(Comparator.comparing(LoggedRating::reviewedAt).reversed())
        .limit(reviewsPerWord)
        .toList();
  }
}
