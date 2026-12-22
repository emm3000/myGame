package com.emm.mygame.backend.learning.curriculum.application.startlesson;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandStartRepository;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.domain.InMemoryCardRepository;
import com.emm.mygame.backend.learning.domain.LessonAlreadyStudiedException;
import com.emm.mygame.backend.learning.domain.LessonNotFoundException;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.overview.domain.LearnerReader;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StartLessonTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant NOW = Instant.parse("2026-12-22T09:00:00Z");
  private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));

  private Instant now = NOW;
  private final InstantSource currentTime = () -> now;
  private Duration waitForTheLock = Duration.ZERO;
  private final InMemoryPlayerRepository players =
      new InMemoryPlayerRepository() {
        @Override
        public void lock(PlayerId id) {
          now = now.plus(waitForTheLock);
        }
      };
  private final InMemoryCardRepository cards = new InMemoryCardRepository();
  private final InMemoryBandStartRepository bandStarts = new InMemoryBandStartRepository();
  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryBandCatalog bands = new InMemoryBandCatalog();
  private final List<PlacementScore> scores = new ArrayList<>();
  private final LearnerReader learners = playerId -> Optional.of(readStored(playerId));

  @BeforeEach
  void teach_a_lesson_of_no_band_and_two_of_band_one() {
    lessons.addLesson(lesson("lesson-1", "home", "food"));
    lessons.addLesson(lesson("lesson-17", "say", "make"));
    lessons.addLesson(lesson("lesson-18", "time", "year"));
    bands.addLesson(Band.ONE, "lesson-17");
    bands.addLesson(Band.ONE, "lesson-18");
  }

  @Test
  void each_word_of_the_lesson_enters_with_the_instant_of_the_clock() {
    start("lesson-1");

    assertThat(cards.findCards(ANA)).containsExactly(entered("food", NOW), entered("home", NOW));
  }

  @Test
  void a_start_answers_the_learner_with_the_cards_it_entered() {
    LearnerSnapshot started = start("lesson-1");

    assertThat(started.learner().heldWordIds()).containsExactlyInAnyOrder("home", "food");
  }

  @Test
  void a_half_entered_lesson_enters_the_rest_alone() {
    cards.saveAll(ANA, List.of(entered("home", YESTERDAY)));

    start("lesson-1");

    assertThat(cards.findCards(ANA))
        .containsExactly(entered("food", NOW), entered("home", YESTERDAY));
  }

  @Test
  void a_lesson_the_curriculum_lacks_is_refused() {
    assertThatThrownBy(() -> start("lesson-999")).isInstanceOf(LessonNotFoundException.class);
  }

  @Test
  void a_lesson_whose_every_word_holds_a_card_is_refused() {
    cards.saveAll(ANA, List.of(entered("home", YESTERDAY), entered("food", YESTERDAY)));

    assertThatThrownBy(() -> start("lesson-1")).isInstanceOf(LessonAlreadyStudiedException.class);
  }

  @Test
  void a_start_that_waited_for_the_lock_is_dated_after_the_wait() {
    waitForTheLock = Duration.ofSeconds(5);

    LearnerSnapshot started = start("lesson-1");

    Instant afterTheWait = NOW.plusSeconds(5);
    assertThat(started.readAt()).isEqualTo(afterTheWait);
    assertThat(started.learner().cards())
        .containsExactly(entered("food", afterTheWait), entered("home", afterTheWait));
  }

  @Test
  void the_first_lesson_of_a_band_starts_the_band() {
    LearnerSnapshot started = start("lesson-17");

    assertThat(started.learner().bandStarts()).containsExactly(new BandStart(Band.ONE, NOW));
  }

  @Test
  void a_lesson_of_a_placed_out_band_starts_no_band() {
    scores.add(new PlacementScore(Band.ONE, 29, YESTERDAY));

    LearnerSnapshot started = start("lesson-17");

    assertThat(started.learner().bandStarts()).isEmpty();
  }

  @Test
  void a_lesson_of_no_band_starts_no_band() {
    LearnerSnapshot started = start("lesson-1");

    assertThat(started.learner().bandStarts()).isEmpty();
  }

  @Test
  void the_next_lesson_of_a_band_keeps_the_instant_the_band_started_at() {
    bandStarts.addIfAbsent(ANA, new BandStart(Band.ONE, YESTERDAY));

    LearnerSnapshot started = start("lesson-18");

    assertThat(started.learner().bandStarts()).containsExactly(new BandStart(Band.ONE, YESTERDAY));
  }

  private static Lesson lesson(String id, String... words) {
    return new Lesson(
        id,
        "At home",
        LessonTopic.DAY_TO_DAY,
        Stream.of(words).map(StartLessonTest::lessonWord).toList());
  }

  private static LessonWord lessonWord(String word) {
    return new LessonWord(
        word,
        List.of(word),
        "glosa",
        "a definition",
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }

  private static HeldCard entered(String wordId, Instant enteredAt) {
    return new HeldCard(wordId, new EnteredCard(enteredAt));
  }

  private StoredLearner readStored(PlayerId playerId) {
    return new StoredLearner(
        cards.findCards(playerId),
        List.of(),
        bandStarts.findStarts(playerId),
        scores,
        Scaffold.ES,
        0);
  }

  private LearnerSnapshot start(String lessonId) {
    var startLesson =
        new StartLesson(
            players,
            learners,
            cards,
            bandStarts,
            lessons,
            bands,
            currentTime.withZone(ZoneOffset.UTC));
    return startLesson.execute(new StartLessonCommand(ANA, lessonId));
  }
}
