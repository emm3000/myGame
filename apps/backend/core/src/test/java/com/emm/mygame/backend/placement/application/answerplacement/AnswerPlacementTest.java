package com.emm.mygame.backend.placement.application.answerplacement;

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
import com.emm.mygame.backend.placement.domain.ClosedPlacement;
import com.emm.mygame.backend.placement.domain.DraftedBand;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementRepository;
import com.emm.mygame.backend.placement.domain.InMemoryPlacementWordCatalog;
import com.emm.mygame.backend.placement.domain.InvalidPlacementAnswersException;
import com.emm.mygame.backend.placement.domain.PlacementAnswer;
import com.emm.mygame.backend.placement.domain.PlacementAnswers;
import com.emm.mygame.backend.placement.domain.PlacementBandNotAskedException;
import com.emm.mygame.backend.placement.domain.PlacementChoice;
import com.emm.mygame.backend.placement.domain.PlacementQuestion;
import com.emm.mygame.backend.placement.domain.PlacementQuestions;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import com.emm.mygame.backend.placement.domain.PlacementView;
import com.emm.mygame.backend.placement.domain.PlacementViews;
import com.emm.mygame.backend.placement.domain.PlacementWord;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AnswerPlacementTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant NOW = Instant.parse("2026-12-20T08:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));
  private static final PlacementSample BAND_ONE_SAMPLE = sample(Band.ONE, 1, 30);

  private final InMemoryPlayerRepository players = new InMemoryPlayerRepository();
  private final InMemoryPlacementRepository placements = new InMemoryPlacementRepository();
  private final InMemoryBandStartRepository bandStarts = new InMemoryBandStartRepository();
  private final InMemoryPlacementWordCatalog words = new InMemoryPlacementWordCatalog();
  private final PlacementQuestions questions = new PlacementQuestions(words);

  @BeforeEach
  void register_ana() {
    players.register(new Player(ANA, "ana@example.com", Scaffold.ES, 0, null));
    DraftedBand.fill(Band.ONE, words, new InMemoryBandCatalog());
    DraftedBand.fill(Band.TWO, words, new InMemoryBandCatalog());
  }

  @Test
  void twenty_nine_right_answers_ask_the_next_band() {
    take();

    AskingPlacement asking =
        assertThat(answer(Band.ONE, answersWithRight(29)))
            .asInstanceOf(type(AskingPlacement.class))
            .actual();

    assertThat(asking.band()).isEqualTo(Band.TWO);
    assertThat(asking.scores()).containsExactly(new PlacementScore(Band.ONE, 29, NOW));
  }

  @Test
  void twenty_eight_right_answers_close_the_placement() {
    take();

    assertThat(answer(Band.ONE, answersWithRight(28)))
        .isEqualTo(new ClosedPlacement(List.of(new PlacementScore(Band.ONE, 28, NOW))));
  }

  @Test
  void the_score_is_stored_with_the_instant_of_the_answer() {
    take();

    answer(Band.ONE, answersWithRight(30));

    assertThat(storedScores()).containsExactly(new PlacementScore(Band.ONE, 30, NOW));
  }

  @Test
  void the_answers_are_graded_under_the_scaffold_at_the_answer() {
    words.add(
        Band.THREE, new PlacementWord("story", "story", "story", "historia", "a tale", false));
    words.add(
        Band.THREE,
        new PlacementWord("history", "history", "history", "historia", "the past", false));
    var sharedGloss = new PlacementSample(Band.THREE, List.of("story", "history"));
    placements.add(ANA, new TakenPlacement(YESTERDAY, List.of(sharedGloss), List.of()));
    players.storeScaffold(ANA, Scaffold.NONE);

    answer(
        Band.THREE,
        questions.buildQuestions(sharedGloss, Scaffold.NONE).stream()
            .map(AnswerPlacementTest::wrongAnswerTo)
            .toList());

    assertThat(storedScores()).containsExactly(new PlacementScore(Band.THREE, 0, NOW));
  }

  @Test
  void a_band_after_the_one_asked_is_refused() {
    take();

    assertRefused(Band.TWO, answersWithRight(30), PlacementBandNotAskedException.class);
  }

  @Test
  void a_band_already_answered_is_refused() {
    take();
    answer(Band.ONE, answersWithRight(30));

    assertRefused(Band.ONE, answersWithRight(30), PlacementBandNotAskedException.class);
  }

  @Test
  void an_answer_to_a_skipped_placement_is_refused() {
    placements.add(ANA, new SkippedPlacement(YESTERDAY));

    assertRefused(Band.ONE, answersWithRight(30), PlacementBandNotAskedException.class);
  }

  @Test
  void an_answer_with_no_placement_is_refused() {
    assertRefused(Band.ONE, answersWithRight(30), PlacementBandNotAskedException.class);
  }

  @Test
  void an_answer_to_a_started_band_is_refused() {
    take();
    bandStarts.addIfAbsent(ANA, new BandStart(Band.ONE, YESTERDAY));

    assertRefused(Band.ONE, answersWithRight(30), PlacementBandNotAskedException.class);
  }

  @Test
  void a_missing_answer_is_refused() {
    take();

    assertRefused(
        Band.ONE, answersWithRight(30).subList(1, 30), InvalidPlacementAnswersException.class);
  }

  @Test
  void a_word_answered_twice_is_refused() {
    take();
    List<PlacementAnswer> repeated = new ArrayList<>(answersWithRight(30));
    repeated.set(29, repeated.getFirst());

    assertRefused(Band.ONE, repeated, InvalidPlacementAnswersException.class);
  }

  @Test
  void an_answer_beside_one_for_each_word_is_refused() {
    take();
    List<PlacementAnswer> oneTooMany = new ArrayList<>(answersWithRight(30));
    oneTooMany.add(new PlacementAnswer("word-31", "any-choice"));

    assertRefused(Band.ONE, oneTooMany, InvalidPlacementAnswersException.class);
  }

  @Test
  void a_choice_the_word_does_not_offer_is_refused() {
    take();
    List<PlacementAnswer> unoffered = new ArrayList<>(answersWithRight(30));
    unoffered.set(0, new PlacementAnswer("word-1", "word-1"));

    assertRefused(Band.ONE, unoffered, InvalidPlacementAnswersException.class);
  }

  @Test
  void a_band_not_asked_is_refused_before_its_answers_are_read() {
    take();

    assertRefused(Band.TWO, List.of(), PlacementBandNotAskedException.class);
  }

  private static PlacementSample sample(Band band, int first, int last) {
    return new PlacementSample(
        band, IntStream.rangeClosed(first, last).mapToObj(number -> "word-" + number).toList());
  }

  private void take() {
    placements.add(
        ANA,
        new TakenPlacement(
            YESTERDAY, List.of(BAND_ONE_SAMPLE, sample(Band.TWO, 31, 60)), List.of()));
  }

  private List<PlacementAnswer> answersWithRight(int rightCount) {
    List<PlacementQuestion> asked = questions.buildQuestions(BAND_ONE_SAMPLE, Scaffold.ES);
    return IntStream.range(0, asked.size())
        .mapToObj(index ->
            index < rightCount ? rightAnswerTo(asked.get(index)) : wrongAnswerTo(asked.get(index)))
        .toList();
  }

  private static PlacementAnswer rightAnswerTo(PlacementQuestion question) {
    return answerWith(question, true);
  }

  private static PlacementAnswer wrongAnswerTo(PlacementQuestion question) {
    return answerWith(question, false);
  }

  private static PlacementAnswer answerWith(PlacementQuestion question, boolean isRight) {
    PlacementChoice chosen =
        question.choices().stream()
            .filter(choice -> choice.word().equals(question.word()) == isRight)
            .findFirst()
            .orElseThrow();
    return new PlacementAnswer(question.word().id(), chosen.choiceId());
  }

  private void assertRefused(
      Band band, List<PlacementAnswer> answers, Class<? extends RuntimeException> refusal) {
    assertThatThrownBy(() -> answer(band, answers)).isInstanceOf(refusal);
  }

  private List<PlacementScore> storedScores() {
    return assertThat(placements.find(ANA)).get(type(TakenPlacement.class)).actual().scores();
  }

  private PlacementView answer(Band band, List<PlacementAnswer> answers) {
    var answerPlacement =
        new AnswerPlacement(
            players,
            placements,
            bandStarts,
            questions,
            new PlacementViews(players, bandStarts, questions),
            Clock.fixed(NOW, ZoneOffset.UTC));
    return answerPlacement.execute(
        new AnswerPlacementCommand(ANA, band, new PlacementAnswers(answers)));
  }
}
