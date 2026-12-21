package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.BandWord;
import com.emm.mygame.backend.platform.domain.RandomSource;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class PlacementOffer {

  private static final int SAMPLE_SIZE = 30;

  private final PlacementWordCatalog words;
  private final BandCatalog bands;

  public PlacementOffer(PlacementWordCatalog words, BandCatalog bands) {
    this.words = words;
    this.bands = bands;
  }

  public boolean isOfferedAfter(List<BandStart> starts) {
    return starts.isEmpty() && !bandsToAsk().isEmpty();
  }

  public List<Band> bandsToAsk() {
    return Arrays.stream(Band.values()).takeWhile(this::canBeAsked).toList();
  }

  public List<PlacementSample> samplesDrawnWith(RandomSource random) {
    return bandsToAsk().stream()
        .map(band ->
            new PlacementSample(band, random.sampleOf(drawableWordIdsOf(band), SAMPLE_SIZE)))
        .toList();
  }

  private boolean canBeAsked(Band band) {
    return isDrafted(band) && isNextBandOpen(band) && hasEnoughWordsToDraw(band);
  }

  private boolean isNextBandOpen(Band band) {
    return band.next()
        .map(next -> bands.wordsOfBand(next).isEmpty() || bands.hasLessons(next))
        .orElse(true);
  }

  private boolean hasEnoughWordsToDraw(Band band) {
    return drawableWordIdsOf(band).size() >= SAMPLE_SIZE;
  }

  private List<String> drawableWordIdsOf(Band band) {
    return words.placementWordsOf(band).stream()
        .filter(word -> !word.isChrome())
        .map(PlacementWord::id)
        .toList();
  }

  private boolean isDrafted(Band band) {
    Set<String> enteredHeadwords =
        words.placementWordsOf(band).stream()
            .map(PlacementWord::headword)
            .collect(Collectors.toSet());
    return bands.wordsOfBand(band).stream()
        .map(BandWord::headword)
        .allMatch(enteredHeadwords::contains);
  }
}
