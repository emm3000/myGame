package com.emm.mygame.backend.placement.application.readplacement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandStartRepository;
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementRepository;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementWordCatalog;
import com.emm.mygame.backend.placement.domain.OfferedPlacement;
import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.PlacementWord;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ReadPlacementTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final BandStart BAND_ONE_START =
      new BandStart(Band.ONE, Instant.parse("2026-12-20T08:00:00Z"));

  private final List<String> touched = new ArrayList<>();
  private final InMemoryPlacementWordCatalog words = new InMemoryPlacementWordCatalog();
  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();

  private final InMemoryPlayerRepository players =
      new InMemoryPlayerRepository() {
        @Override
        public void lock(PlayerId id) {
          touched.add("lock " + id.value());
        }
      };

  private final InMemoryPlacementRepository placements =
      new InMemoryPlacementRepository() {
        @Override
        public Optional<Placement> find(PlayerId playerId) {
          touched.add("placement");
          return super.find(playerId);
        }
      };

  private final InMemoryBandStartRepository bandStarts =
      new InMemoryBandStartRepository() {
        @Override
        public List<BandStart> startsOf(PlayerId playerId) {
          touched.add("band starts");
          return super.startsOf(playerId);
        }
      };

  @Test
  void a_placement_is_offered_to_a_player_who_started_no_band() {
    fillBandOne();

    assertThat(read()).isEqualTo(new OfferedPlacement());
  }

  @Test
  void a_placement_is_closed_to_a_player_who_started_a_band() {
    fillBandOne();
    bandStarts.store(ANA, BAND_ONE_START);

    assertThat(read()).isEqualTo(new ClosedPlacement());
  }

  @Test
  void a_placement_is_closed_to_a_player_who_skipped_it() {
    fillBandOne();
    placements.add(ANA, new SkippedPlacement(Instant.parse("2026-12-20T08:00:00Z")));

    assertThat(read()).isEqualTo(new ClosedPlacement());
  }

  @Test
  void a_taken_placement_does_not_read_as_closed_before_its_questions_can_be_asked() {
    placements.add(
        ANA, new TakenPlacement(Instant.parse("2026-12-20T08:00:00Z"), List.of(), List.of()));

    assertThatThrownBy(this::read).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void a_placement_is_closed_while_no_band_can_be_asked() {
    assertThat(read()).isEqualTo(new ClosedPlacement());
  }

  @Test
  void the_player_is_locked_before_the_first_read() {
    read();

    assertThat(touched).containsExactly("lock " + ANA.value(), "placement", "band starts");
  }

  private PlacementView read() {
    var readPlacement =
        new ReadPlacement(players, placements, bandStarts, new PlacementOffer(words, bands));
    return readPlacement.execute(new ReadPlacementCommand(ANA));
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
