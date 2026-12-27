package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.BandWord;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

class BandCatalogAdapter implements BandCatalog {

  private final Map<Band, List<BandWord>> words;
  private final Map<String, Band> lessonBands;

  BandCatalogAdapter(LessonFiles files) {
    Set<String> chromeHeadwords =
        files.chromeLessons().stream()
            .flatMap(lesson -> lesson.words().stream())
            .map(word -> LessonWord.toHeadword(word.lemma()))
            .collect(Collectors.toUnmodifiableSet());
    this.words =
        files.bandHeadwords().bands().entrySet().stream()
            .collect(
                Collectors.groupingBy(
                    Map.Entry::getValue,
                    Collectors.mapping(
                        listed ->
                            new BandWord(
                                listed.getKey(), chromeHeadwords.contains(listed.getKey())),
                        Collectors.toUnmodifiableList())));
    this.lessonBands =
        files.laterLessons().stream()
            .filter(lesson -> !lesson.teachesOnlyUnits() && !lesson.teachesOnlyWorkWords())
            .collect(
                Collectors.toUnmodifiableMap(
                    LessonOfFiles::id,
                    lesson -> bandOf(lesson, files.headwords()),
                    (first, _) -> first));
  }

  @Override
  public Optional<Band> findBandOfLesson(String lessonId) {
    return Optional.ofNullable(lessonBands.get(lessonId));
  }

  @Override
  public List<BandWord> findWordsOfBand(Band band) {
    return words.getOrDefault(band, List.of());
  }

  @Override
  public boolean hasLessons(Band band) {
    return lessonBands.containsValue(band);
  }

  private static Band bandOf(LessonOfFiles lesson, HeadwordList headwords) {
    return lesson.words().stream()
        .map(word -> headwords.findBand(word.lemma()))
        .flatMap(Optional::stream)
        .min(Comparator.naturalOrder())
        .orElseThrow(
            () -> new IllegalStateException(lesson.id() + " teaches no word of ngsl-1.2.csv"));
  }
}
