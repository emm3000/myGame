package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.answers.domain.SentenceComparison;
import com.emm.mygame.backend.learning.answers.domain.WordComparison;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.retention.domain.NewlyRetainedLesson;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.AnsweredReview;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.ComparedAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.NearMissAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.RatedAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.SameSentenceAnswer;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class SubmitReviewAnswerResponseTest {

  private static final JsonMapper JSON = new JsonMapper();

  @Test
  void a_correct_verdict_names_the_lesson_it_retained() {
    var retained = new NewlyRetainedLesson("lesson-1", List.of("home", "school"));

    assertThat(verdictOn(MemoryRating.GOOD, retained))
        .isEqualTo(
            JSON.readTree(
                """
                {"kind":"correct","word":"food","gloss":"comida",
                 "dueAt":"2027-01-08T15:00:00.000Z","stableWordCount":5,"retainedWordCount":4,
                 "retainedLesson":{"lessonId":"lesson-1","words":["home","school"]}}
                """));
  }

  @Test
  void a_correct_verdict_writes_null_for_no_retained_lesson() {
    assertThat(verdictOn(MemoryRating.HARD, null))
        .isEqualTo(
            JSON.readTree(
                """
                {"kind":"correct","word":"food","gloss":"comida",
                 "dueAt":"2027-01-08T15:00:00.000Z","stableWordCount":5,"retainedWordCount":4,
                 "retainedLesson":null}
                """));
  }

  @Test
  void a_wrong_verdict_has_no_field_for_a_retained_lesson() {
    assertThat(verdictOn(MemoryRating.AGAIN, null))
        .isEqualTo(
            JSON.readTree(
                """
                {"kind":"wrong","word":"food","gloss":"comida",
                 "dueAt":"2027-01-08T15:00:00.000Z","stableWordCount":5,"retainedWordCount":4}
                """));
  }

  @Test
  void a_near_miss_is_its_kind_alone() {
    var response = SubmitReviewAnswerResponse.of(new NearMissAnswer());

    assertThat(JSON.<JsonNode>valueToTree(response))
        .isEqualTo(JSON.readTree("{\"verdict\":{\"kind\":\"nearMiss\"}}"));
  }

  @Test
  void the_sentence_of_the_frame_is_a_correct_verdict_with_its_frame() {
    var same = new SameSentenceAnswer("Eat your food.", ratedAnswer(MemoryRating.GOOD, null));

    assertThat(verdictOn(same))
        .isEqualTo(
            JSON.readTree(
                """
                {"kind":"correct","word":"food","gloss":"comida",
                 "dueAt":"2027-01-08T15:00:00.000Z","stableWordCount":5,"retainedWordCount":4,
                 "retainedLesson":null,"frame":"Eat your food."}
                """));
  }

  @Test
  void a_compared_sentence_marks_each_span_of_the_frame_and_of_the_typed_text() {
    var comparison =
        new WordComparison("food", SentenceComparison.of("Eat your food.", "Eat food now"));

    assertThat(verdictOn(new ComparedAnswer(comparison)))
        .isEqualTo(
            JSON.readTree(
                """
                {"kind":"comparison","word":"food",
                 "frame":[{"text":"Eat","isMissed":false},{"text":" ","isMissed":false},
                          {"text":"your","isMissed":true},{"text":" ","isMissed":false},
                          {"text":"food","isMissed":false},{"text":".","isMissed":false}],
                 "typed":[{"text":"Eat","isExtra":false},{"text":" ","isExtra":false},
                          {"text":"food","isExtra":false},{"text":" ","isExtra":false},
                          {"text":"now","isExtra":true}]}
                """));
  }

  @ParameterizedTest
  @MethodSource("answersThatHoldText")
  void an_answer_never_prints_a_word_a_frame_or_what_was_typed(AnsweredReview answered) {
    assertThat(SubmitReviewAnswerResponse.of(answered))
        .asString()
        .doesNotContain("food", "comida", "Eat", "your", "now");
  }

  private static Stream<AnsweredReview> answersThatHoldText() {
    return Stream.of(
        new ComparedAnswer(
            new WordComparison("food", SentenceComparison.of("Eat your food.", "Eat food now"))),
        new SameSentenceAnswer("Eat your food.", ratedAnswer(MemoryRating.GOOD, null)),
        ratedAnswer(MemoryRating.GOOD, new NewlyRetainedLesson("lesson-1", List.of("food"))),
        ratedAnswer(MemoryRating.AGAIN, null));
  }

  private static JsonNode verdictOn(MemoryRating rating, NewlyRetainedLesson retained) {
    return verdictOn(ratedAnswer(rating, retained));
  }

  private static JsonNode verdictOn(AnsweredReview answered) {
    return JSON.<JsonNode>valueToTree(SubmitReviewAnswerResponse.of(answered)).get("verdict");
  }

  private static RatedAnswer ratedAnswer(MemoryRating rating, NewlyRetainedLesson retained) {
    var rated =
        new RatedReview(
            rating,
            new EnteredCard(Instant.EPOCH),
            Instant.parse("2027-01-08T15:00:00Z"),
            5,
            4,
            retained);
    return new RatedAnswer("food", "comida", rated);
  }
}
