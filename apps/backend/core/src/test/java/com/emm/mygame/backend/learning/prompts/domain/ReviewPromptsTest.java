package com.emm.mygame.backend.learning.prompts.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.answers.domain.FrameWordSpan;
import com.emm.mygame.backend.learning.answers.domain.TypedWordSpan;
import com.emm.mygame.backend.learning.answers.domain.WordComparison;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryBandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.InMemoryLessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.frames.domain.FrameSpan;
import com.emm.mygame.backend.learning.frames.domain.InMemoryFrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.LinkedText;
import com.emm.mygame.backend.learning.frames.domain.PlainSpan;
import com.emm.mygame.backend.learning.frames.domain.PlainText;
import com.emm.mygame.backend.learning.frames.domain.SupportedSpan;
import com.emm.mygame.backend.learning.memory.domain.CardInReview;
import com.emm.mygame.backend.learning.memory.domain.CardOnStep;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.memory.domain.RecalledMemory;
import com.emm.mygame.backend.learning.memory.domain.StepPhase;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.reviews.domain.AnswerGrade;
import com.emm.mygame.backend.learning.reviews.domain.DueReview;
import com.emm.mygame.backend.learning.reviews.domain.PendingReview;
import com.emm.mygame.backend.learning.reviews.domain.RecognitionChoice;
import com.emm.mygame.backend.learning.reviews.domain.TaughtWord;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReviewPromptsTest {

  private static final Instant ENTERED_AT = Instant.parse("2026-11-10T09:00:00Z");

  private static final MemoryCard ENTERED = new EnteredCard(ENTERED_AT);
  private static final MemoryCard RELEARNT_PAST_THE_GLOSS =
      new CardOnStep(ENTERED_AT, StepPhase.LEARNING, 1, memoryOf(31), false);
  private static final MemoryCard IN_REVIEW = new CardInReview(ENTERED_AT, memoryOf(3), false);
  private static final MemoryCard STABLE = new CardInReview(ENTERED_AT, memoryOf(11), false);

  private static final String SCHOOL_FRAME = "My school is in town near home.";
  private static final String SCHOOL_GAPPED = "My ____ is in town near home.";
  private static final String STUDENT_GAPPED = "The student walks to ____ in town.";

  private static final LessonWord SCHOOL =
      new LessonWord(
          "word-1",
          List.of("school", "schools"),
          "escuela",
          "a place where children learn",
          new WordFrame(SCHOOL_FRAME, SCHOOL_GAPPED),
          List.of());
  private static final LessonWord HOME =
      wordOf("word-2", "home", "hogar", "the place where you live");
  private static final LessonWord TOWN = wordOf("word-3", "town", "pueblo", "a small city");
  private static final LessonWord STUDENT =
      wordOf("word-4", "student", "estudiante", "Schools are full of them");
  private static final LessonWord FIND_OUT =
      wordOf("word-5", "find out", "averiguar", "to learn a fact");

  private static final Lesson HOME_LESSON =
      new Lesson("lesson-1", "At home", LessonTopic.DAY_TO_DAY, List.of(SCHOOL, HOME, STUDENT));
  private static final Lesson TOWN_LESSON =
      new Lesson("lesson-2", "Around town", LessonTopic.DAY_TO_DAY, List.of(TOWN, FIND_OUT));

  private final InMemoryLessonCatalog lessons = new InMemoryLessonCatalog();
  private final InMemoryFrameCatalog frames = new InMemoryFrameCatalog();

  @BeforeEach
  void teach_both_lessons() {
    lessons.addLesson(HOME_LESSON);
    lessons.addLesson(TOWN_LESSON);
    frames.addFrame(
        "word-1",
        new PlainText("My "),
        new LinkedText("school", "word-1"),
        new PlainText(" is in "),
        new LinkedText("town", "word-3"),
        new PlainText(" near "),
        new LinkedText("home", "word-2"),
        new PlainText("."));
    frames.addFrame(
        "word-1",
        new PlainText("My ____ is in "),
        new LinkedText("town", "word-3"),
        new PlainText(" near "),
        new LinkedText("home", "word-2"),
        new PlainText("."));
    frames.addAnswerForms("word-1", "school", "schools");
    frames.addAnswerForms("word-5", "find", "finds", "found", "finding", "out");
  }

  @Test
  void a_recognition_shows_the_word_in_its_frame() {
    RecognitionPrompt prompt = recognitionOf(schoolHeldWith(ENTERED), SCHOOL_FRAME);

    assertThat(prompt.word()).isEqualTo("school");
    assertThat(textOf(prompt.frame())).isEqualTo(SCHOOL_FRAME);
  }

  @Test
  void a_recognition_offers_the_meanings_of_the_held_words_of_its_lesson() {
    RecognitionPrompt prompt = recognitionOf(schoolHeldWith(ENTERED), SCHOOL_FRAME);

    assertThat(prompt.choices())
        .extracting(OfferedMeaning::meaning)
        .containsExactlyInAnyOrder("escuela", "hogar");
  }

  @Test
  void the_choice_that_shows_the_meaning_of_the_word_is_graded_correct() {
    DueReview review = schoolHeldWith(ENTERED);

    OfferedMeaning right =
        recognitionOf(review, SCHOOL_FRAME).choices().stream()
            .filter(choice -> choice.meaning().equals("escuela"))
            .findFirst()
            .orElseThrow();

    assertThat(review.gradeChoice(right.choiceId())).isEqualTo(AnswerGrade.CORRECT);
  }

  @Test
  void a_recognition_offers_the_choices_its_review_is_graded_on() {
    DueReview review = schoolHeldWith(ENTERED);
    var learnerWithNoOtherWord =
        new StoredLearner(List.of(review.held()), List.of(), List.of(), List.of(), Scaffold.ES, 0);

    var prompt =
        (RecognitionPrompt)
            new ReviewPrompts(learnerWithNoOtherWord, lessons, new InMemoryBandCatalog(), frames)
                .buildPrompt(review, new PendingReview(false, SCHOOL_FRAME, null, null));

    assertThat(prompt.choices())
        .extracting(OfferedMeaning::choiceId)
        .containsExactlyElementsOf(
            review.recognitionChoices().stream().map(RecognitionChoice::choiceId).toList());
  }

  @Test
  void a_recall_shows_the_meaning_and_the_gapped_frame() {
    RecallPrompt prompt = recallOf(schoolHeldWith(IN_REVIEW), SCHOOL_GAPPED, Scaffold.ES);

    assertThat(prompt.meaning()).isEqualTo("escuela");
    assertThat(textOf(prompt.gappedFrame())).isEqualTo(SCHOOL_GAPPED);
  }

  @Test
  void a_recall_with_no_scaffold_shows_the_definition() {
    RecallPrompt prompt = recallOf(schoolHeldWith(IN_REVIEW), SCHOOL_GAPPED, Scaffold.NONE);

    assertThat(prompt.meaning()).isEqualTo("a place where children learn");
  }

  @Test
  void a_sentence_shows_what_a_recall_shows() {
    RecallPrompt recall = recallOf(schoolHeldWith(IN_REVIEW), SCHOOL_GAPPED, Scaffold.ES);
    SentencePrompt sentence = sentenceOf(SCHOOL_GAPPED, null);

    assertThat(new RecallPrompt(sentence.meaning(), sentence.gappedFrame())).isEqualTo(recall);
  }

  @Test
  void a_sentence_nobody_typed_has_no_comparison() {
    assertThat(sentenceOf(SCHOOL_GAPPED, null).comparison()).isEmpty();
  }

  @Test
  void a_frame_the_content_no_longer_has_is_one_plain_span() {
    RecallPrompt prompt = recallOf(schoolHeldWith(IN_REVIEW), "I walk to ____.", Scaffold.ES);

    assertThat(prompt.gappedFrame()).containsExactly(new PlainSpan("I walk to ____."));
  }

  @Test
  void a_recognition_withholds_the_help_that_equals_a_choice() {
    RecognitionPrompt prompt = recognitionOf(schoolHeldWith(ENTERED), SCHOOL_FRAME);

    assertThat(supportedTextsOf(prompt.frame())).containsExactly("town");
  }

  @Test
  void a_recognition_withholds_the_asked_word_when_no_choice_shows_its_help() {
    RecognitionPrompt prompt = recognitionOf(schoolHeldWith(RELEARNT_PAST_THE_GLOSS), SCHOOL_FRAME);

    assertThat(supportedTextsOf(prompt.frame())).containsExactly("town");
  }

  @Test
  void a_word_the_frame_links_twice_is_withheld_at_both_places() {
    frames.addFrame(
        "word-5",
        new PlainText("We will "),
        new LinkedText("find", "word-5"),
        new PlainText(" "),
        new LinkedText("out", "word-5"),
        new PlainText(" in "),
        new LinkedText("town", "word-3"),
        new PlainText("."));

    RecognitionPrompt prompt =
        recognitionOf(findOutHeldWith(RELEARNT_PAST_THE_GLOSS), "We will find out in town.");

    assertThat(supportedTextsOf(prompt.frame())).containsExactly("town");
  }

  @Test
  void a_recall_keeps_the_help_that_holds_no_form_of_the_answer() {
    RecallPrompt prompt = recallOf(schoolHeldWith(IN_REVIEW), SCHOOL_GAPPED, Scaffold.ES);

    assertThat(supportedTextsOf(prompt.gappedFrame())).containsExactly("town", "home");
  }

  @Test
  void a_recall_withholds_the_help_that_holds_a_form_of_the_answer() {
    addStudentFrame();

    RecallPrompt prompt = recallOf(schoolHeldWith(IN_REVIEW), STUDENT_GAPPED, Scaffold.NONE);

    assertThat(supportedTextsOf(prompt.gappedFrame())).containsExactly("town");
  }

  @Test
  void a_recall_withholds_the_asked_word_outside_its_gap() {
    frames.addFrame(
        "word-5",
        new PlainText("We will ____ ____ what they "),
        new LinkedText("find", "word-5"),
        new PlainText("."));

    RecallPrompt prompt =
        recallOf(findOutHeldWith(IN_REVIEW), "We will ____ ____ what they find.", Scaffold.ES);

    assertThat(supportedTextsOf(prompt.gappedFrame())).isEmpty();
  }

  @Test
  void a_whole_recall_never_holds_the_asked_word() {
    addStudentFrame();

    RecallPrompt prompt = recallOf(schoolHeldWith(IN_REVIEW), STUDENT_GAPPED, Scaffold.NONE);

    assertThat(prompt.toString()).contains("student").doesNotContainIgnoringCase("school");
  }

  @Test
  void a_sentence_withholds_the_help_that_holds_a_form_of_the_answer() {
    addStudentFrame();

    SentencePrompt prompt =
        (SentencePrompt) promptOf(schoolHeldWith(STABLE), STUDENT_GAPPED, null, Scaffold.NONE);

    assertThat(supportedTextsOf(prompt.gappedFrame())).containsExactly("town");
  }

  @Test
  void a_waiting_sentence_is_compared_with_the_frame_that_was_shown() {
    WordComparison comparison =
        sentenceOf(SCHOOL_GAPPED, "My school is town near home.").comparison().orElseThrow();

    assertThat(comparison.word()).isEqualTo("school");
    assertThat(comparison.sentence().frame())
        .filteredOn(FrameWordSpan::isMissed)
        .containsExactly(new FrameWordSpan("in", true));
    assertThat(comparison.sentence().typed()).noneMatch(TypedWordSpan::isExtra);
  }

  @Test
  void a_waiting_sentence_whose_frame_left_the_content_has_no_comparison() {
    assertThat(sentenceOf("I walk to ____.", "I walk to school.").comparison()).isEmpty();
  }

  private void addStudentFrame() {
    frames.addFrame(
        "word-1",
        new PlainText("The "),
        new LinkedText("student", "word-4"),
        new PlainText(" walks to ____ in "),
        new LinkedText("town", "word-3"),
        new PlainText("."));
  }

  private RecognitionPrompt recognitionOf(DueReview review, String shownFrame) {
    return (RecognitionPrompt) promptOf(review, shownFrame, null, Scaffold.ES);
  }

  private RecallPrompt recallOf(DueReview review, String shownFrame, Scaffold scaffold) {
    return (RecallPrompt) promptOf(review, shownFrame, null, scaffold);
  }

  private SentencePrompt sentenceOf(String shownFrame, String typedSentence) {
    return (SentencePrompt)
        promptOf(schoolHeldWith(STABLE), shownFrame, typedSentence, Scaffold.ES);
  }

  private ReviewPrompt promptOf(
      DueReview review, String shownFrame, String typedSentence, Scaffold scaffold) {
    var learner =
        new StoredLearner(review.learnerCards(), List.of(), List.of(), List.of(), scaffold, 0);
    return new ReviewPrompts(learner, lessons, new InMemoryBandCatalog(), frames)
        .buildPrompt(review, new PendingReview(false, shownFrame, null, typedSentence));
  }

  private static DueReview schoolHeldWith(MemoryCard card) {
    var school = new HeldCard("word-1", card);
    return new DueReview(
        new TaughtWord(HOME_LESSON, SCHOOL),
        school,
        List.of(school, new HeldCard("word-2", ENTERED)));
  }

  private static DueReview findOutHeldWith(MemoryCard card) {
    var findOut = new HeldCard("word-5", card);
    return new DueReview(new TaughtWord(TOWN_LESSON, FIND_OUT), findOut, List.of(findOut));
  }

  private static String textOf(List<FrameSpan> spans) {
    return String.join("", spans.stream().map(FrameSpan::text).toList());
  }

  private static List<String> supportedTextsOf(List<FrameSpan> spans) {
    return spans.stream().filter(SupportedSpan.class::isInstance).map(FrameSpan::text).toList();
  }

  private static RecalledMemory memoryOf(double stability) {
    return new RecalledMemory(stability, 5, ENTERED_AT.plus(Duration.ofDays(2)), MemoryRating.GOOD);
  }

  private static LessonWord wordOf(String id, String lemma, String gloss, String definition) {
    return new LessonWord(
        id,
        List.of(lemma),
        gloss,
        definition,
        new WordFrame("It is here.", "It is ____."),
        List.of());
  }
}
