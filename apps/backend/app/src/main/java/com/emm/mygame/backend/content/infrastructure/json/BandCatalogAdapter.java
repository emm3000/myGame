package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.BandWord;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

class BandCatalogAdapter implements BandCatalog {

  private final Map<Band, List<BandWord>> words;
  private final Set<Band> taughtBands;

  BandCatalogAdapter(LessonFiles files) {
    this.words =
        files.bandHeadwords().bands().entrySet().stream()
            .collect(
                Collectors.groupingBy(
                    Map.Entry::getValue,
                    Collectors.mapping(
                        listed -> new BandWord(listed.getKey()), Collectors.toUnmodifiableList())));
    this.taughtBands =
        files.laterLessons().stream()
            .filter(lesson -> !lesson.teachesOnlyUnits() && !lesson.teachesOnlyWorkWords())
            .map(lesson -> bandOf(lesson, files.headwords()))
            .collect(Collectors.toUnmodifiableSet());
  }

  @Override
  public List<BandWord> wordsOfBand(Band band) {
    return words.getOrDefault(band, List.of());
  }

  @Override
  public boolean hasLessons(Band band) {
    return taughtBands.contains(band);
  }

  private static Band bandOf(LessonOfFiles lesson, HeadwordList headwords) {
    return lesson.words().stream()
        .map(word -> headwords.bandOf(word.lemma()))
        .flatMap(Optional::stream)
        .min(Comparator.naturalOrder())
        .orElseThrow(
            () -> new IllegalStateException(lesson.id() + " teaches no word of ngsl-1.2.csv"));
  }
}
