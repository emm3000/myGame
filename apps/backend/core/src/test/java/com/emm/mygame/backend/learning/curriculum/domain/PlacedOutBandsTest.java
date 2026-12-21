package com.emm.mygame.backend.learning.curriculum.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PlacedOutBandsTest {

  private static final Instant TAKEN_AT = Instant.parse("2026-11-12T09:12:00Z");

  private final InMemoryBandCatalog catalog = new InMemoryBandCatalog();

  @Test
  void are_the_bands_scored_29_or_more() {
    List<PlacementScore> scores =
        List.of(
            new PlacementScore(Band.ONE, 30, TAKEN_AT),
            new PlacementScore(Band.TWO, 29, TAKEN_AT),
            new PlacementScore(Band.THREE, 28, TAKEN_AT));

    assertThat(PlacedOutBands.of(scores).bands()).containsExactlyInAnyOrder(Band.ONE, Band.TWO);
  }

  @Test
  void cover_a_lesson_of_a_placed_out_band() {
    catalog.addLesson(Band.ONE, "lesson-2");

    assertThat(bandOnePlacedOut().cover(DraftedLesson.of("lesson-2", "glass"), catalog)).isTrue();
  }

  @Test
  void do_not_cover_a_lesson_of_another_band() {
    catalog.addLesson(Band.TWO, "lesson-2");

    assertThat(bandOnePlacedOut().cover(DraftedLesson.of("lesson-2", "glass"), catalog)).isFalse();
  }

  @Test
  void do_not_cover_a_lesson_of_no_band() {
    var everyBandPlacedOut = new PlacedOutBands(Set.of(Band.values()));

    assertThat(everyBandPlacedOut.cover(DraftedLesson.of("lesson-1", "home"), catalog)).isFalse();
  }

  private static PlacedOutBands bandOnePlacedOut() {
    return new PlacedOutBands(Set.of(Band.ONE));
  }
}
