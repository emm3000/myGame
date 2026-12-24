package com.emm.mygame.backend.learning.reviews.application.serveduereviews;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.InMemoryFrameCatalog;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.overview.domain.InMemoryLearnerReader;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.prompts.domain.DueReviewShowing;
import com.emm.mygame.backend.learning.prompts.domain.PromptedReview;
import com.emm.mygame.backend.learning.prompts.domain.RecallPrompt;
import com.emm.mygame.backend.learning.prompts.domain.RecognitionPrompt;
import com.emm.mygame.backend.learning.prompts.domain.SentencePrompt;
import com.emm.mygame.backend.learning.reviews.domain.InMemoryPendingReviewRepository;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.ReviewCalendar;
import com.emm.mygame.backend.learning.reviews.domain.UnknownWordException;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServeDueReviewsTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant NOW = Instant.parse("2026-12-21T09:00:00Z");
  private static final MemoryCard DUE_RECOGNITION = new EnteredCard(NOW);
  private static final MemoryCard DUE_RECALL = inReview(1, NOW.minus(Duration.ofDays(1)));
  private static final MemoryCard DUE_SENTENCE = inReview(7, NOW.minus(Duration.ofDays(7)));
  private static final HeldCard FOOD_NOT_DUE =
      new HeldCard("food", new EnteredCard(NOW.plusSeconds(600)));
  private static final String ANCHOR_GAPPED = "I walk to ____ every day.";
  private static final LessonWord SCHOOL =
      new LessonWord(
          "school",
          List.of("school"),
          "escuela",
          "a place where children learn",
          new WordFrame("I walk to school every day.", ANCHOR_GAPPED),
          List.of(
              new LaterFrame("lesson-2", new WordFrame("My school is new.", "My ____ is new."))));

  private final MovingClock clock = new MovingClock();
  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryLearnerReader learners = new InMemoryLearnerReader();
  private final InMemoryPendingReviewRepository pendingReviews =
      new InMemoryPendingReviewRepository();

  @BeforeEach
  void teach_two_lessons() {
    lessons.addLesson(lessonOf("lesson-1", SCHOOL, wordOf("home")));
    lessons.addLesson(lessonOf("lesson-2", wordOf("food")));
  }

  @Test
  void a_due_review_names_its_word_its_lesson_and_its_due_instant() {
    hold(new HeldCard("school", DUE_RECOGNITION));

    PromptedReview review = serve().due().getFirst();

    assertThat(review.wordId()).isEqualTo("school");
    assertThat(review.lessonId()).isEqualTo("lesson-1");
    assertThat(review.dueAt()).isEqualTo(NOW);
  }

  @Test
  void the_review_due_the_longest_is_served_first() {
    hold(
        new HeldCard("home", DUE_RECOGNITION),
        new HeldCard("school", new EnteredCard(NOW.minusSeconds(60))));

    assertThat(serve().due()).extracting(PromptedReview::wordId).containsExactly("school", "home");
  }

  @Test
  void a_recognition_is_served_its_whole_anchor_frame() {
    hold(new HeldCard("school", DUE_RECOGNITION), FOOD_NOT_DUE);

    assertThat(textOf(((RecognitionPrompt) serve().due().getFirst().prompt()).frame()))
        .isEqualTo("I walk to school every day.");
  }

  @Test
  void a_recall_is_served_a_later_frame_once_the_stage_reaches_its_lesson() {
    hold(new HeldCard("school", DUE_RECALL), FOOD_NOT_DUE);

    assertThat(recallFrameOf(serve())).isEqualTo("My ____ is new.");
  }

  @Test
  void a_frame_shown_for_the_first_time_is_kept() {
    hold(new HeldCard("school", DUE_RECALL));

    serve();

    assertThatAnaWaitsOn(new PendingReview(false, ANCHOR_GAPPED, null, null));
  }

  @Test
  void a_second_read_shows_the_same_frame() {
    hold(new HeldCard("school", DUE_RECALL));

    DueReviews first = serve();
    DueReviews second = serve();

    assertThat(second.due()).isEqualTo(first.due());
  }

  @Test
  void a_read_after_the_stage_grew_shows_the_frame_first_shown() {
    hold(new HeldCard("school", DUE_RECALL));
    serve();
    hold(new HeldCard("school", DUE_RECALL), FOOD_NOT_DUE);

    assertThat(recallFrameOf(serve())).isEqualTo(ANCHOR_GAPPED);
  }

  @Test
  void the_first_frame_of_a_hinted_review_keeps_its_hint_and_its_near_miss() {
    hold(new HeldCard("school", DUE_RECALL));
    pendingReviews.saveAll(ANA, Map.of("school", new PendingReview(true, null, "scool", null)));

    serve();

    assertThatAnaWaitsOn(new PendingReview(true, ANCHOR_GAPPED, "scool", null));
  }

  @Test
  void a_typed_sentence_that_waits_for_its_grade_is_compared() {
    hold(new HeldCard("school", DUE_SENTENCE));
    pendingReviews.saveAll(
        ANA,
        Map.of(
            "school", new PendingReview(false, ANCHOR_GAPPED, null, "I walk school every days")));

    assertThat(((SentencePrompt) serve().due().getFirst().prompt()).comparison()).isPresent();
  }

  @Test
  void a_review_not_yet_due_is_not_served() {
    hold(FOOD_NOT_DUE);

    assertThat(serve().due()).isEmpty();
  }

  @Test
  void a_review_not_yet_due_keeps_no_frame() {
    hold(FOOD_NOT_DUE);

    serve();

    assertThat(pendingReviews.findPendingReviews(ANA)).isEmpty();
  }

  @Test
  void a_due_card_whose_word_left_the_lessons_refuses_the_whole_read() {
    hold(new HeldCard("home", DUE_RECOGNITION), new HeldCard("left", DUE_RECOGNITION));

    assertThatThrownBy(this::serve).isInstanceOf(UnknownWordException.class);
  }

  @Test
  void a_refused_read_keeps_no_frame() {
    hold(new HeldCard("home", DUE_RECOGNITION), new HeldCard("left", DUE_RECOGNITION));

    assertThatThrownBy(this::serve).isInstanceOf(UnknownWordException.class);

    assertThat(pendingReviews.findPendingReviews(ANA)).isEmpty();
  }

  @Test
  void a_card_not_yet_due_whose_word_left_the_lessons_refuses_nothing() {
    hold(
        new HeldCard("home", DUE_RECOGNITION),
        new HeldCard("left", new EnteredCard(NOW.plusSeconds(600))));

    assertThat(serve().due()).extracting(PromptedReview::wordId).containsExactly("home");
  }

  @Test
  void the_lesson_of_a_due_word_never_reviewed_is_read_first() {
    hold(new HeldCard("school", DUE_RECOGNITION), FOOD_NOT_DUE);

    assertThat(serve().readFirstLessonIds()).containsExactly("lesson-1");
  }

  @Test
  void the_next_due_instant_is_the_earliest_one_after_the_read() {
    var homeDueAfterFood = new HeldCard("home", new EnteredCard(NOW.plusSeconds(1200)));
    hold(new HeldCard("school", DUE_RECOGNITION), homeDueAfterFood, FOOD_NOT_DUE);

    assertThat(serve().nextDueAt()).contains(NOW.plusSeconds(600));
  }

  @Test
  void a_learner_with_every_card_due_has_no_next_due_instant() {
    hold(new HeldCard("school", DUE_RECOGNITION));

    assertThat(serve().nextDueAt()).isEmpty();
  }

  @Test
  void a_review_that_comes_due_during_the_read_is_the_next_one_due() {
    hold(new HeldCard("school", new EnteredCard(NOW.plusMillis(1))));
    clock.moveAtEachReadBy(Duration.ofSeconds(1));

    assertThat(serve().nextDueAt()).contains(NOW.plusMillis(1));
  }

  @Test
  void a_review_that_comes_due_while_the_read_waits_for_the_lock_is_served() {
    hold(FOOD_NOT_DUE);
    var lockedByAnotherDevice =
        new InMemoryPlayerRepository() {
          @Override
          public void lock(PlayerId id) {
            clock.moveBy(Duration.ofSeconds(600));
          }
        };

    assertThat(serveWith(lockedByAnotherDevice).due())
        .extracting(PromptedReview::wordId)
        .containsExactly("food");
  }

  private void hold(HeldCard... cards) {
    learners.store(
        ANA, new StoredLearner(List.of(cards), List.of(), List.of(), List.of(), Scaffold.ES, 0));
  }

  private DueReviews serve() {
    return serveWith(new InMemoryPlayerRepository());
  }

  private DueReviews serveWith(InMemoryPlayerRepository players) {
    var showing =
        new DueReviewShowing(
            lessons, new InMemoryBandCatalog(), new InMemoryFrameCatalog(), pendingReviews);
    var calendar = new ReviewCalendar(MemoryTerms.DEFAULT);
    return new ServeDueReviews(players, learners, calendar, showing, lessons, clock)
        .execute(new ServeDueReviewsCommand(ANA));
  }

  private void assertThatAnaWaitsOn(PendingReview expected) {
    assertThat(pendingReviews.find(ANA, "school"))
        .get()
        .usingRecursiveComparison()
        .isEqualTo(expected);
  }

  private static String recallFrameOf(DueReviews reviews) {
    return textOf(((RecallPrompt) reviews.due().getFirst().prompt()).gappedFrame());
  }

  private static String textOf(List<FrameSpan> spans) {
    return String.join("", spans.stream().map(FrameSpan::text).toList());
  }

  private static MemoryCard inReview(double stability, Instant lastReviewAt) {
    var memory = new RecalledMemory(stability, 5, lastReviewAt, MemoryRating.GOOD);
    return new CardInReview(lastReviewAt.minus(Duration.ofDays(3)), memory, false);
  }

  private static Lesson lessonOf(String id, LessonWord... words) {
    return new Lesson(id, "At school", LessonTopic.DAY_TO_DAY, List.of(words));
  }

  private static LessonWord wordOf(String id) {
    return new LessonWord(
        id,
        List.of(id),
        "glosa",
        "a definition",
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }

  private static final class MovingClock extends Clock {

    private Instant now = NOW;
    private Duration stepAfterEachRead = Duration.ZERO;

    void moveBy(Duration step) {
      now = now.plus(step);
    }

    void moveAtEachReadBy(Duration step) {
      stepAfterEachRead = step;
    }

    @Override
    public Instant instant() {
      Instant read = now;
      moveBy(stepAfterEachRead);
      return read;
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }
  }
}
