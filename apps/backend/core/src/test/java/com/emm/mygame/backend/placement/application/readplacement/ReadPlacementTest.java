package com.emm.mygame.backend.placement.application.readplacement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.InstanceOfAssertFactories.type;

import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.Player;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandStartRepository;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.AskingPlacement;
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.DraftedBand;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementRepository;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementWordCatalog;
import com.emm.mygame.backend.placement.domain.OfferedPlacement;
import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.PlacementChoice;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementQuestions;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.PlacementViews;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReadPlacementTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant BEGUN_AT = Instant.parse("2026-12-20T08:00:00Z");
  private static final PlacementScore BAND_ONE_SCORE = new PlacementScore(Band.ONE, 30, BEGUN_AT);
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
        public List<BandStart> findStarts(PlayerId playerId) {
          touched.add("band starts");
          return super.findStarts(playerId);
        }
      };

  @BeforeEach
  void register_ana() {
    players.register(new Player(ANA, "ana@example.com", Scaffold.ES, 0, null));
  }

  @Test
  void a_placement_is_offered_to_a_player_who_started_no_band() {
    DraftedBand.fill(Band.ONE, words, bands);

    assertThat(read()).isEqualTo(new OfferedPlacement());
  }

  @Test
  void a_placement_is_closed_to_a_player_who_started_a_band() {
    DraftedBand.fill(Band.ONE, words, bands);
    bandStarts.addIfAbsent(ANA, BAND_ONE_START);

    assertThat(read()).isEqualTo(new ClosedPlacement(List.of()));
  }

  @Test
  void a_placement_is_closed_to_a_player_who_skipped_it() {
    DraftedBand.fill(Band.ONE, words, bands);
    placements.add(ANA, new SkippedPlacement(Instant.parse("2026-12-20T08:00:00Z")));

    assertThat(read()).isEqualTo(new ClosedPlacement(List.of()));
  }

  @Test
  void a_taken_placement_asks_the_first_band_with_no_score() {
    take(BAND_ONE_SCORE);

    assertThat(readAsking().band()).isEqualTo(Band.TWO);
  }

  @Test
  void a_taken_placement_is_closed_once_the_band_it_asks_is_started() {
    take();
    bandStarts.addIfAbsent(ANA, BAND_ONE_START);

    assertThat(read()).isEqualTo(new ClosedPlacement(List.of()));
  }

  @Test
  void a_taken_placement_is_closed_once_every_band_has_a_score() {
    take(BAND_ONE_SCORE, new PlacementScore(Band.TWO, 30, BEGUN_AT));

    assertThat(read()).isInstanceOf(ClosedPlacement.class);
  }

  @Test
  void a_closed_placement_shows_its_scores() {
    var bandTwoScore = new PlacementScore(Band.TWO, 12, BEGUN_AT);
    take(BAND_ONE_SCORE, bandTwoScore);

    assertThat(read()).isEqualTo(new ClosedPlacement(List.of(BAND_ONE_SCORE, bandTwoScore)));
  }

  @Test
  void a_placement_that_asks_the_next_band_shows_the_scores_so_far() {
    take(BAND_ONE_SCORE);

    assertThat(readAsking().scores()).containsExactly(BAND_ONE_SCORE);
  }

  @Test
  void a_taken_placement_is_closed_once_a_band_scored_28() {
    take(new PlacementScore(Band.ONE, 28, BEGUN_AT));

    assertThat(read()).isInstanceOf(ClosedPlacement.class);
  }

  @Test
  void a_taken_placement_asks_the_next_band_once_a_band_scored_29() {
    take(new PlacementScore(Band.ONE, 29, BEGUN_AT));

    assertThat(readAsking().band()).isEqualTo(Band.TWO);
  }

  @Test
  void a_taken_placement_shows_the_meanings_of_the_scaffold_at_the_read() {
    take();
    assertThat(readMeanings()).containsExactlyInAnyOrder("gloss-word-1", "gloss-word-2");

    players.storeScaffold(ANA, Scaffold.NONE);

    assertThat(readMeanings()).containsExactlyInAnyOrder("definition-word-1", "definition-word-2");
  }

  @Test
  void two_reads_of_a_taken_placement_answer_the_same_choice_ids() {
    take();

    assertThat(readChoiceIds()).hasSize(4).isEqualTo(readChoiceIds());
  }

  @Test
  void a_sample_whose_words_all_left_the_lessons_is_asked_with_no_question() {
    placements.add(
        ANA,
        new TakenPlacement(
            BEGUN_AT, List.of(new PlacementSample(Band.ONE, List.of("word-gone"))), List.of()));

    assertThat(read()).isEqualTo(new AskingPlacement(Band.ONE, List.of(), Scaffold.ES, List.of()));
  }

  @Test
  void a_placement_is_closed_while_no_band_can_be_asked() {
    assertThat(read()).isEqualTo(new ClosedPlacement(List.of()));
  }

  @Test
  void the_player_is_locked_before_the_first_read() {
    read();

    assertThat(touched).containsExactly("lock " + ANA.value(), "placement", "band starts");
  }

  private void take(PlacementScore... scores) {
    DraftedBand.fill(Band.ONE, words, bands);
    placements.add(
        ANA,
        new TakenPlacement(
            BEGUN_AT,
            List.of(
                new PlacementSample(Band.ONE, List.of("word-1", "word-2")),
                new PlacementSample(Band.TWO, List.of("word-3"))),
            List.of(scores)));
  }

  private AskingPlacement readAsking() {
    return assertThat(read()).asInstanceOf(type(AskingPlacement.class)).actual();
  }

  private List<String> readMeanings() {
    AskingPlacement asking = readAsking();
    return asking.questions().getFirst().choices().stream()
        .map(choice -> choice.word().meaningUnder(asking.scaffold()))
        .toList();
  }

  private List<String> readChoiceIds() {
    return readAsking().questions().stream()
        .flatMap(question -> question.choices().stream())
        .map(PlacementChoice::choiceId)
        .toList();
  }

  private PlacementView read() {
    var readPlacement =
        new ReadPlacement(
            players,
            placements,
            bandStarts,
            new PlacementOffer(words, bands),
            new PlacementViews(players, bandStarts, new PlacementQuestions(words)));
    return readPlacement.execute(new ReadPlacementCommand(ANA));
  }
}
