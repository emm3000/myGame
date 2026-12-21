package com.emm.mygame.backend.placement.application.skipplacement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandStartRepository;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementRepository;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementWordCatalog;
import com.emm.mygame.backend.placement.domain.PlacementAdmission;
import com.emm.mygame.backend.placement.domain.PlacementAlreadyTakenException;
import com.emm.mygame.backend.placement.domain.PlacementNotOfferedException;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.PlacementWord;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SkipPlacementTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final InMemoryPlacementRepository placements = new InMemoryPlacementRepository();
  private final InMemoryBandStartRepository bandStarts = new InMemoryBandStartRepository();
  private final InMemoryPlacementWordCatalog words = new InMemoryPlacementWordCatalog();
  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();

  @Test
  void a_skip_is_stored_with_the_instant_of_the_clock() {
    fillBandOne();

    skip();

    assertThat(placements.find(ANA)).contains(new SkippedPlacement(NOW));
  }

  @Test
  void a_skip_is_refused_once_a_placement_is_stored() {
    fillBandOne();
    placements.add(ANA, new SkippedPlacement(YESTERDAY));

    assertThatThrownBy(this::skip).isInstanceOf(PlacementAlreadyTakenException.class);
  }

  @Test
  void a_skip_is_refused_to_a_player_who_started_a_band() {
    fillBandOne();
    bandStarts.store(ANA, new BandStart(Band.ONE, YESTERDAY));

    assertThatThrownBy(this::skip).isInstanceOf(PlacementNotOfferedException.class);
  }

  @Test
  void a_stored_placement_refuses_a_skip_before_a_started_band_does() {
    fillBandOne();
    placements.add(ANA, new SkippedPlacement(YESTERDAY));
    bandStarts.store(ANA, new BandStart(Band.ONE, YESTERDAY));

    assertThatThrownBy(this::skip).isInstanceOf(PlacementAlreadyTakenException.class);
  }

  private PlacementView skip() {
    var admission =
        new PlacementAdmission(placements, bandStarts, new PlacementOffer(words, bands));
    var skipPlacement =
        new SkipPlacement(players, placements, admission, Clock.fixed(NOW, ZoneOffset.UTC));
    return skipPlacement.execute(new SkipPlacementCommand(ANA));
  }

  private void fillBandOne() {
    bands.addLesson(Band.ONE);
    IntStream.rangeClosed(1, 30)
        .mapToObj(number -> "word-" + number)
        .forEach(name -> {
          bands.listWord(Band.ONE, name);
          words.add(
              Band.ONE,
              new PlacementWord(name, name, name, "gloss-" + name, "definition-" + name, false));
        });
  }
}
