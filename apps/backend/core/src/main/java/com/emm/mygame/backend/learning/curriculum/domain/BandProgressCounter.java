package com.emm.mygame.backend.learning.curriculum.domain;

import com.emm.mygame.backend.learning.domain.HeldCard;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class BandProgressCounter {

  private final LessonCatalog lessonCatalog;
  private final BandCatalog bandCatalog;

  public BandProgressCounter(LessonCatalog lessonCatalog, BandCatalog bandCatalog) {
    this.lessonCatalog = lessonCatalog;
    this.bandCatalog = bandCatalog;
  }

  public List<BandProgress> countHeldWords(List<BandStart> starts, List<HeldCard> cards) {
    Set<String> heldHeadwords = findHeldHeadwords(cards);
    return starts.stream().map(start -> measureProgress(start.band(), heldHeadwords)).toList();
  }

  private Set<String> findHeldHeadwords(List<HeldCard> cards) {
    return cards.stream()
        .map(card -> findWord(card.wordId()))
        .flatMap(Optional::stream)
        .map(LessonWord::headword)
        .collect(Collectors.toUnmodifiableSet());
  }

  private Optional<LessonWord> findWord(String wordId) {
    return lessonCatalog
        .findLessonOfWord(wordId)
        .flatMap(
            lesson -> lesson.words().stream().filter(word -> word.id().equals(wordId)).findFirst());
  }

  private BandProgress measureProgress(Band band, Set<String> heldHeadwords) {
    List<BandWord> cardWords =
        bandCatalog.findWordsOfBand(band).stream().filter(word -> !word.isChrome()).toList();
    long count = cardWords.stream().filter(word -> heldHeadwords.contains(word.headword())).count();
    return new BandProgress(band, (int) count, cardWords.size());
  }
}
