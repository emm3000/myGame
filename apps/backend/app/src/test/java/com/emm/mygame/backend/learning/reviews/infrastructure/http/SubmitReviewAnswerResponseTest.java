package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.retention.domain.NewlyRetainedLesson;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.NearMissAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.RatedAnswer;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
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

  private static JsonNode verdictOn(MemoryRating rating, NewlyRetainedLesson retained) {
    var rated =
        new RatedReview(
            rating,
            new EnteredCard(Instant.EPOCH),
            Instant.parse("2027-01-08T15:00:00Z"),
            5,
            4,
            retained);
    var response = SubmitReviewAnswerResponse.of(new RatedAnswer("food", "comida", rated));
    return JSON.<JsonNode>valueToTree(response).get("verdict");
  }
}
