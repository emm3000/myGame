package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.placement.domain.PlacementWord;
import com.emm.mygame.backend.placement.domain.PlacementWordCatalog;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

class PlacementWordCatalogAdapter implements PlacementWordCatalog {

  private final Map<Band, List<PlacementWord>> words = new EnumMap<>(Band.class);

  PlacementWordCatalogAdapter(LessonFiles files) {
    HeadwordList bandHeadwords = files.bandHeadwords();
    Set<String> chromeWordIds =
        files.chromeLessons().stream()
            .flatMap(lesson -> lesson.words().stream())
            .map(LexiconEntry::id)
            .collect(Collectors.toSet());
    for (LexiconEntry entry : files.lexicon()) {
      if (entry.isGlossedAndDefined()) {
        PlacementWord word = placementWordOf(entry, chromeWordIds.contains(entry.id()));
        bandHeadwords
            .bandOf(entry.lemma())
            .ifPresent(band -> words.computeIfAbsent(band, _ -> new ArrayList<>()).add(word));
      }
    }
  }

  @Override
  public List<PlacementWord> placementWordsOf(Band band) {
    return List.copyOf(words.getOrDefault(band, List.of()));
  }

  private static PlacementWord placementWordOf(LexiconEntry entry, boolean isChrome) {
    return new PlacementWord(
        entry.id(),
        HeadwordList.headwordOf(entry.lemma()),
        entry.lemma(),
        entry.gloss().es(),
        entry.definition(),
        isChrome);
  }
}
