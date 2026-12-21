package com.emm.mygame.backend.placement.application.beginplacement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import com.emm.mygame.backend.placement.domain.DraftedBand;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementRepository;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementWordCatalog;
import com.emm.mygame.backend.placement.domain.PlacementAdmission;
import com.emm.mygame.backend.placement.domain.PlacementAlreadyTakenException;
import com.emm.mygame.backend.placement.domain.PlacementNotOfferedException;
import com.emm.mygame.backend.placement.domain.PlacementOffer;
import com.emm.mygame.backend.placement.domain.PlacementQuestions;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.PlacementViews;
import com.emm.mygame.backend.placement.domain.PlacementWord;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import com.emm.mygame.backend.platform.domain.InMemoryRandomSource;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BeginPlacementTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final InMemoryPlacementRepository placements = new InMemoryPlacementRepository();
  private final InMemoryBandStartRepository bandStarts = new InMemoryBandStartRepository();
  private final InMemoryPlacementWordCatalog words = new InMemoryPlacementWordCatalog();
  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();

  @BeforeEach
  void register_ana() {
    players.register(new Player(ANA, "ana@example.com", Scaffold.NONE, 0, null));
  }

  @Test
  void a_begun_placement_draws_30_words_of_each_band_in_band_order() {
    DraftedBand.fill(Band.ONE, words, bands);
    DraftedBand.fill(Band.TWO, words, bands);

    begin();

    assertThat(storedPlacement().samples())
        .containsExactly(
            new PlacementSample(Band.ONE, wordIds(1, 30)),
            new PlacementSample(Band.TWO, wordIds(31, 60)));
  }

  @Test
  void a_chrome_word_is_never_drawn() {
    words.add(
        Band.ONE, new PlacementWord("chrome-1", "home", "home", "hogar", "where you live", true));
    DraftedBand.fill(Band.ONE, words, bands);

    begin();

    assertThat(storedPlacement().samples())
        .containsExactly(new PlacementSample(Band.ONE, wordIds(1, 30)));
  }

  @Test
  void a_begun_placement_is_stored_with_the_instant_of_the_clock() {
    DraftedBand.fill(Band.ONE, words, bands);

    begin();

    assertThat(storedPlacement().begunAt()).isEqualTo(NOW);
  }

  @Test
  void a_begun_placement_asks_the_words_of_band_1_under_the_players_scaffold() {
    DraftedBand.fill(Band.ONE, words, bands);

    AskingPlacement asking = assertThat(begin()).asInstanceOf(type(AskingPlacement.class)).actual();

    assertThat(asking.band()).isEqualTo(Band.ONE);
    assertThat(asking.scaffold()).isEqualTo(Scaffold.NONE);
    assertThat(asking.questions())
        .extracting(question -> question.word().id())
        .isEqualTo(wordIds(1, 30));
  }

  @Test
  void a_placement_is_refused_once_one_is_stored() {
    DraftedBand.fill(Band.ONE, words, bands);
    placements.add(ANA, new SkippedPlacement(YESTERDAY));

    assertThatThrownBy(this::begin).isInstanceOf(PlacementAlreadyTakenException.class);
  }

  @Test
  void a_placement_is_refused_to_a_player_who_started_a_band() {
    DraftedBand.fill(Band.ONE, words, bands);
    bandStarts.addIfAbsent(ANA, new BandStart(Band.ONE, YESTERDAY));

    assertThatThrownBy(this::begin).isInstanceOf(PlacementNotOfferedException.class);
  }

  private static List<String> wordIds(int first, int last) {
    return IntStream.rangeClosed(first, last).mapToObj(number -> "word-" + number).toList();
  }

  private TakenPlacement storedPlacement() {
    return assertThat(placements.find(ANA)).get(type(TakenPlacement.class)).actual();
  }

  private PlacementView begin() {
    var offer = new PlacementOffer(words, bands);
    var beginPlacement =
        new BeginPlacement(
            players,
            placements,
            new PlacementAdmission(placements, bandStarts, offer),
            offer,
            new PlacementViews(players, bandStarts, new PlacementQuestions(words)),
            new InMemoryRandomSource(),
            Clock.fixed(NOW, ZoneOffset.UTC));
    return beginPlacement.execute(new BeginPlacementCommand(ANA));
  }
}
