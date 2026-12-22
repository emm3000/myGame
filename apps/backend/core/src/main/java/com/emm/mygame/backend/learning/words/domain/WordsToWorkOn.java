package com.emm.mygame.backend.learning.words.domain;

import java.util.List;
import java.util.Set;

public record WordsToWorkOn(List<WordToWorkOn> shown, int keptCount) {

  public WordsToWorkOn {
    shown = List.copyOf(shown);
  }

  static WordsToWorkOn choose(
      List<CardWithReviews> cards, Set<String> keptWordIds, WordsToWorkOnTerms terms) {
    List<WordToWorkOn> missed =
        cards.stream()
            .filter(card -> card.misses().size() >= terms.misses())
            .map(WordToWorkOn::from)
            .sorted(WordToWorkOn.MOST_MISSED_FIRST)
            .toList();
    List<WordToWorkOn> notKept =
        missed.stream().filter(word -> !keptWordIds.contains(word.wordId())).toList();
    return new WordsToWorkOn(
        notKept.stream().limit(terms.wordsPerRead()).toList(), missed.size() - notKept.size());
  }
}
