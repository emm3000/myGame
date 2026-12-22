package com.emm.mygame.backend.learning.frames.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardSchedule;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.learning.scaffold.domain.SupportLanguage;
import com.emm.mygame.backend.learning.scaffold.domain.SupportPlace;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.TimeZone;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class KeepGoingWordsTest {

  private static final Instant READ_AT = Instant.parse("2026-11-12T10:00:00Z");
  private static final Instant DAY_START = Instant.parse("2026-11-12T00:00:00Z");
  private static final Instant DAY_END = Instant.parse("2026-11-12T23:59:59.999Z");

  private static final WordFrame ANCHOR = frameOf("We have a new home in this town.");
  private static final WordFrame SCHOOL = frameOf("My home is near the school.");
  private static final WordFrame WORK = frameOf("They work at home every week.");
  private static final WordFrame DOOR = frameOf("Her home has a red door.");

  private static final WordSupport SUPPORT =
      new WordSupport(SupportPlace.BESIDE, "hogar", SupportLanguage.ES);

  private static final String LOWER_OF_EQUAL_HASH = "word-121498";
  private static final String HIGHER_OF_EQUAL_HASH = "word-376770";

  private InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryFrameCatalog frames = new InMemoryFrameCatalog();

  @BeforeEach
  void teach_five_words() {
    lessons.addLesson(
        lessonOf(
            "lesson-1",
            wordOf("home", "home"),
            wordOf("school", "school"),
            wordOf("work", "work"),
            wordOf("money", "money"),
            wordOf("food", "food")));
  }

  @Test
  void a_word_due_in_exactly_a_day_is_offered() {
    HeldCard dueIn86400Seconds = reviewedAt("home", READ_AT, 1);

    assertThat(offeredWordIds(READ_AT, dueIn86400Seconds)).containsExactly("home");
  }

  @Test
  void a_word_due_one_second_before_a_day_is_left_out() {
    HeldCard dueIn86399Seconds = reviewedAt("home", READ_AT.minusSeconds(1), 1);

    assertThat(offeredWordIds(READ_AT, dueIn86399Seconds)).isEmpty();
  }

  @Test
  void a_word_never_reviewed_is_left_out_however_far_its_due_instant() {
    var enteredAWeekAhead = new HeldCard("home", new EnteredCard(READ_AT.plus(Duration.ofDays(7))));

    assertThat(offeredWordIds(READ_AT, enteredAWeekAhead)).isEmpty();
  }

  @Test
  void the_words_come_in_the_order_hono_gives_the_day() {
    assertThat(offeredWordIds(READ_AT, fiveCards()))
        .containsExactly("school", "money", "work", "food", "home");
  }

  @Test
  void the_order_lasts_from_the_first_to_the_last_millisecond_of_the_utc_day() {
    assertThat(offeredWordIds(DAY_END, fiveCards()))
        .isEqualTo(offeredWordIds(DAY_START, fiveCards()));
  }

  @Test
  void the_order_changes_at_midnight_utc() {
    assertThat(offeredWordIds(DAY_END.plusMillis(1), fiveCards()))
        .containsExactly("money", "food", "work", "school", "home");
  }

  @Test
  void the_day_is_utc_whatever_the_zone_of_the_server() {
    TimeZone zoneOfTheMachine = TimeZone.getDefault();
    TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
    try {
      assertThat(offeredWordIds(DAY_START, fiveCards()))
          .containsExactly("school", "money", "work", "food", "home");
    } finally {
      TimeZone.setDefault(zoneOfTheMachine);
    }
  }

  @Test
  void two_words_of_an_equal_hash_are_ordered_by_word_id() {
    lessons.addLesson(
        lessonOf(
            "lesson-2",
            wordOf(HIGHER_OF_EQUAL_HASH, "river"),
            wordOf(LOWER_OF_EQUAL_HASH, "bridge")));

    assertThat(
            offeredWordIds(
                READ_AT,
                reviewedAt(HIGHER_OF_EQUAL_HASH, READ_AT, 30),
                reviewedAt(LOWER_OF_EQUAL_HASH, READ_AT, 30)))
        .containsExactly(LOWER_OF_EQUAL_HASH, HIGHER_OF_EQUAL_HASH);
  }

  private static HeldCard[] fiveCards() {
    return Stream.of("home", "school", "work", "money", "food")
        .map(wordId -> reviewedAt(wordId, DAY_START, 30))
        .toArray(HeldCard[]::new);
  }

  @Test
  void a_word_no_lesson_holds_any_more_is_not_offered() {
    assertThat(offeredWordIds(READ_AT, reviewedAt("river", READ_AT, 30))).isEmpty();
  }

  @Test
  void ten_words_are_offered_after_the_ones_no_lesson_holds_leave() {
    List<String> taught = IntStream.range(0, 12).mapToObj(number -> "taught-" + number).toList();
    lessons.addLesson(
        lessonOf("lesson-2", taught.stream().map(id -> wordOf(id, id)).toArray(LessonWord[]::new)));
    Stream<String> removed = IntStream.range(0, 12).mapToObj(number -> "removed-" + number);
    HeldCard[] cards =
        Stream.concat(removed, taught.stream())
            .map(wordId -> reviewedAt(wordId, READ_AT, 30))
            .toArray(HeldCard[]::new);

    assertThat(offeredWordIds(READ_AT, cards)).hasSize(10).isSubsetOf(taught);
  }

  @Test
  void the_frame_the_next_recall_shows_is_left_out() {
    teachHomeWithLaterFrames(
        new LaterFrame("lesson-2", SCHOOL),
        new LaterFrame("lesson-3", WORK),
        new LaterFrame("lesson-4", DOOR));

    assertThat(framesOfHomeReviewedAt(READ_AT)).containsExactly(ANCHOR.frame(), SCHOOL.frame());
    assertThat(framesOfHomeReviewedAt(READ_AT.minus(Duration.ofDays(1))))
        .containsExactly(ANCHOR.frame(), WORK.frame());
  }

  @Test
  void a_later_frame_with_the_words_of_the_recalled_one_stays() {
    teachHomeWithLaterFrames(
        new LaterFrame("lesson-2", SCHOOL), new LaterFrame("lesson-3", frameOf(SCHOOL.frame())));

    assertThat(framesOfHomeReviewedAt(READ_AT)).containsExactly(ANCHOR.frame(), SCHOOL.frame());
  }

  @Test
  void the_anchor_stays_when_the_next_recall_shows_it() {
    teachHomeWithLaterFrames(new LaterFrame("lesson-4", DOOR));

    assertThat(framesOfHomeReviewedAt(READ_AT)).containsExactly(ANCHOR.frame());
  }

  @Test
  void a_single_word_shows_its_own_support_in_its_frame() {
    frames.addFrame(
        "home",
        new PlainText("We have a new "),
        new LinkedText("home", "home"),
        new PlainText(" in this town."));

    assertThat(offerWords(READ_AT, reviewedAt("home", READ_AT, 3)))
        .containsExactly(
            new KeepGoingWord(
                "home",
                List.of(
                    List.of(
                        new PlainSpan("We have a new "),
                        new SupportedSpan("home", "home", SUPPORT),
                        new PlainSpan(" in this town.")))));
  }

  @Test
  void a_unit_withholds_itself_alone_in_its_frame() {
    lessons.addLesson(lessonOf("lesson-2", wordOf("find-out", "find out")));
    frames.addFrame(
        "find-out",
        new PlainText("We have a new "),
        new LinkedText("home", "home"),
        new PlainText(" in this "),
        new LinkedText("town.", "find-out"));

    assertThat(offerWords(READ_AT, reviewedAt("find-out", READ_AT, 3)))
        .containsExactly(
            new KeepGoingWord(
                "find-out",
                List.of(
                    List.of(
                        new PlainSpan("We have a new "),
                        new SupportedSpan("home", "home", SUPPORT),
                        new PlainSpan(" in this "),
                        new UnsupportedSpan("town.", "find-out")))));
  }

  private void teachHomeWithLaterFrames(LaterFrame... laterFrames) {
    lessons = new InMemoryLessonCatalog();
    lessons.addLesson(lessonOf("lesson-1", wordOf("home", "home", laterFrames)));
    lessons.addLesson(lessonOf("lesson-2", wordOf("river", "river")));
    lessons.addLesson(lessonOf("lesson-3", wordOf("bridge", "bridge")));
    lessons.addLesson(lessonOf("lesson-4", wordOf("door", "door")));
  }

  private List<String> framesOfHomeReviewedAt(Instant reviewedAt) {
    var studiedInLesson2 = new HeldCard("river", new EnteredCard(READ_AT));
    var studiedInLesson3 = new HeldCard("bridge", new EnteredCard(READ_AT));
    List<KeepGoingWord> offered =
        offerWords(READ_AT, reviewedAt("home", reviewedAt, 30), studiedInLesson2, studiedInLesson3);
    return offered.getFirst().frames().stream()
        .map(spans -> String.join("", spans.stream().map(FrameSpan::text).toList()))
        .toList();
  }

  private List<String> offeredWordIds(Instant readAt, HeldCard... cards) {
    return offerWords(readAt, cards).stream().map(KeepGoingWord::wordId).toList();
  }

  private List<KeepGoingWord> offerWords(Instant readAt, HeldCard... cards) {
    var keepGoing =
        new KeepGoingWords(
            lessons,
            new InMemoryBandCatalog(),
            frames,
            new CardSchedule(MemoryTerms.DEFAULT),
            new KeepGoingTerms(10, 86_400));
    var learner =
        new StoredLearner(List.of(cards), List.of(), List.of(), List.of(), Scaffold.ES, 0);
    return keepGoing.offerWords(new LearnerSnapshot(learner, readAt));
  }

  private static HeldCard reviewedAt(String wordId, Instant reviewedAt, double stabilityDays) {
    var memory = new RecalledMemory(stabilityDays, 5, reviewedAt, MemoryRating.GOOD);
    return new HeldCard(wordId, new CardInReview(reviewedAt, memory, false));
  }

  private static Lesson lessonOf(String id, LessonWord... words) {
    return new Lesson(id, "At home", LessonTopic.DAY_TO_DAY, List.of(words));
  }

  private static LessonWord wordOf(String id, String lemma, LaterFrame... laterFrames) {
    return new LessonWord(
        id, List.of(lemma), "hogar", "the place where you live", ANCHOR, List.of(laterFrames));
  }

  private static WordFrame frameOf(String frame) {
    return new WordFrame(frame, frame.replace("home", "____"));
  }
}
