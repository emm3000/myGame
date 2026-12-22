package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.RatedAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitsentencegrade.GradedSentence;
import com.emm.mygame.backend.learning.reviews.domain.RatedReview;
import com.emm.mygame.backend.learning.reviews.domain.SentenceGrade;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class SubmitSentenceGradeResponseTest {

  private static final JsonMapper JSON = new JsonMapper();

  @Test
  void a_close_sentence_is_a_close_verdict() {
    assertThat(JSON.<JsonNode>valueToTree(responseTo(SentenceGrade.CLOSE)))
        .isEqualTo(
            JSON.readTree(
                """
                {"verdict":{"kind":"close","word":"food","gloss":"comida",
                 "dueAt":"2027-01-08T15:00:00.000Z","stableWordCount":5,"retainedWordCount":4}}
                """));
  }

  @Test
  void a_missed_word_is_a_wrong_verdict() {
    assertThat(JSON.<JsonNode>valueToTree(responseTo(SentenceGrade.MISSED)))
        .isEqualTo(
            JSON.readTree(
                """
                {"verdict":{"kind":"wrong","word":"food","gloss":"comida",
                 "dueAt":"2027-01-08T15:00:00.000Z","stableWordCount":5,"retainedWordCount":4}}
                """));
  }

  @ParameterizedTest
  @EnumSource
  void a_response_never_prints_its_word_or_its_gloss(SentenceGrade grade) {
    assertThat(responseTo(grade)).asString().doesNotContain("food", "comida");
  }

  private static SubmitSentenceGradeResponse responseTo(SentenceGrade grade) {
    var rated =
        new RatedReview(
            MemoryRating.HARD,
            new EnteredCard(Instant.EPOCH),
            Instant.parse("2027-01-08T15:00:00Z"),
            5,
            4,
            null);
    return SubmitSentenceGradeResponse.of(
        new GradedSentence(grade, new RatedAnswer("food", "comida", rated)));
  }
}
