package com.emm.mygame.backend.placement.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.platform.domain.InMemoryRandomSource;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PlacementOfferTest {

  private final InMemoryPlacementWordCatalog words = new InMemoryPlacementWordCatalog();
  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();
  private final PlacementOffer offer = new PlacementOffer(words, bands);

  @Test
  void is_offered_to_a_player_with_no_started_band() {
    fillBand(Band.ONE, 30);

    assertThat(offer.isOfferedAfter(List.of())).isTrue();
  }

  @Test
  void is_not_offered_once_a_band_is_started() {
    fillBand(Band.ONE, 30);
    var bandOneStart = new BandStart(Band.ONE, Instant.parse("2026-11-12T09:00:00Z"));

    assertThat(offer.isOfferedAfter(List.of(bandOneStart))).isFalse();
  }

  @Test
  void is_not_offered_while_band_1_is_partly_drafted() {
    fillBand(Band.ONE, 30);
    bands.listWord(Band.ONE, "undrafted");

    assertThat(offer.isOfferedAfter(List.of())).isFalse();
  }

  @Test
  void a_band_that_lists_no_word_is_not_asked() {
    fillBand(Band.ONE, 30);

    assertThat(offer.bandsToAsk()).containsExactly(Band.ONE);
  }

  @Test
  void no_band_after_one_that_cannot_be_asked_is_asked() {
    fillBand(Band.ONE, 30);
    fillBand(Band.TWO, 30);
    bands.listWord(Band.TWO, "undrafted");
    fillBand(Band.THREE, 30);

    assertThat(offer.bandsToAsk()).containsExactly(Band.ONE);
  }

  @Test
  void a_band_with_29_words_to_draw_is_not_asked() {
    fillBand(Band.ONE, 29);

    assertThat(offer.bandsToAsk()).isEmpty();
  }

  @Test
  void a_chrome_word_is_not_one_of_the_30_words_to_draw() {
    fillBand(Band.ONE, 29);
    addEntries(Band.ONE, 1, true);

    assertThat(offer.bandsToAsk()).isEmpty();
  }

  @Test
  void a_band_is_not_asked_while_the_next_one_lists_words_and_has_no_lesson() {
    fillBand(Band.ONE, 30);
    addEntries(Band.TWO, 30, false);

    assertThat(offer.bandsToAsk()).isEmpty();
  }

  @Test
  void the_last_band_is_asked_with_no_band_after_it() {
    fillBand(Band.ONE, 30);
    fillBand(Band.TWO, 30);
    fillBand(Band.THREE, 30);

    assertThat(offer.bandsToAsk()).containsExactly(Band.ONE, Band.TWO, Band.THREE);
  }

  @Test
  void a_chrome_word_counts_among_the_words_that_have_an_entry() {
    fillBand(Band.ONE, 30);
    addEntries(Band.ONE, 1, true);

    assertThat(offer.bandsToAsk()).containsExactly(Band.ONE);
  }

  @Test
  void a_word_that_shares_its_headword_with_a_chrome_one_is_drawn() {
    fillBand(Band.ONE, 29);
    bands.listChromeWord(Band.ONE, "home");
    words.add(
        Band.ONE, new PlacementWord("word-home", "home", "home", "hogar", "where you live", false));

    assertThat(offer.samplesDrawnWith(new InMemoryRandomSource()))
        .flatExtracting(PlacementSample::wordIds)
        .contains("word-home");
  }

  @Test
  void a_band_with_an_undrafted_chrome_word_is_not_asked() {
    fillBand(Band.ONE, 30);
    bands.listChromeWord(Band.ONE, "undrafted");

    assertThat(offer.bandsToAsk()).isEmpty();
  }

  private void fillBand(Band band, int count) {
    addEntries(band, count, false);
    bands.addLesson(band, "lesson-of-band-" + band);
  }

  private void addEntries(Band band, int count, boolean isChrome) {
    IntStream.rangeClosed(1, count)
        .mapToObj(number -> (isChrome ? "chrome-" : "card-") + band + "-" + number)
        .forEach(name -> addEntry(band, name, isChrome));
  }

  private void addEntry(Band band, String name, boolean isChrome) {
    bands.listWord(band, name);
    words.add(
        band,
        new PlacementWord(
            "word-" + name, name, name, "gloss-" + name, "definition-" + name, isChrome));
  }
}
