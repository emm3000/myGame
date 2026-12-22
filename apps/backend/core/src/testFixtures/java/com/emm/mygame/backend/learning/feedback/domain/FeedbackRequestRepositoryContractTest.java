package com.emm.mygame.backend.learning.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

public abstract class FeedbackRequestRepositoryContractTest {

  protected static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  protected static final PlayerId BRUNO = new PlayerId(new UUID(0, 2));

  private static final Instant NOON = Instant.parse("2026-12-04T12:00:00Z");
  private static final Instant ONE = NOON.plus(Duration.ofHours(1));
  private static final String READING = "i go home .";
  private static final SentenceFeedback CORRECTED = new CorrectedSentence("I am going home.");
  private static final FeedbackFailure TIMED_OUT = new FeedbackFailure("TimedOut");

  protected abstract FeedbackRequestRepository requests();

  @Test
  void finds_no_answer_for_a_reading_no_request_asked() {
    requests().record(requestOf(1, ANA, NOON));
    requests().recordEnd(idOf(1), answerOf(CORRECTED));

    assertThat(requests().findAnswer("i go to school .")).isEmpty();
  }

  @Test
  void finds_the_correction_a_request_ended_with() {
    requests().record(requestOf(1, ANA, NOON));

    requests().recordEnd(idOf(1), answerOf(CORRECTED));

    assertThat(requests().findAnswer(READING)).contains(CORRECTED);
  }

  @Test
  void finds_that_a_sentence_was_natural() {
    requests().record(requestOf(1, ANA, NOON));

    requests().recordEnd(idOf(1), answerOf(new NaturalSentence()));

    assertThat(requests().findAnswer(READING)).contains(new NaturalSentence());
  }

  @Test
  void finds_that_a_sentence_was_unclear() {
    requests().record(requestOf(1, ANA, NOON));

    requests().recordEnd(idOf(1), answerOf(new UnclearSentence()));

    assertThat(requests().findAnswer(READING)).contains(new UnclearSentence());
  }

  @Test
  void finds_the_earliest_answer_to_a_reading_whoever_asked() {
    requests().record(requestOf(1, ANA, ONE));
    requests().record(requestOf(2, BRUNO, NOON));
    requests().recordEnd(idOf(1), answerOf(new NaturalSentence()));
    requests().recordEnd(idOf(2), answerOf(CORRECTED));

    assertThat(requests().findAnswer(READING)).contains(CORRECTED);
  }

  @Test
  void finds_no_answer_in_a_request_with_no_end_yet() {
    requests().record(requestOf(1, ANA, NOON));

    assertThat(requests().findAnswer(READING)).isEmpty();
  }

  @Test
  void finds_no_answer_in_a_request_that_failed() {
    requests().record(requestOf(1, ANA, NOON));

    requests().recordEnd(idOf(1), TIMED_OUT);

    assertThat(requests().findAnswer(READING)).isEmpty();
  }

  @Test
  void finds_the_answer_to_a_reading_asked_again_after_a_failure() {
    requests().record(requestOf(1, ANA, NOON));
    requests().recordEnd(idOf(1), TIMED_OUT);
    requests().record(requestOf(2, ANA, ONE));

    requests().recordEnd(idOf(2), answerOf(CORRECTED));

    assertThat(requests().findAnswer(READING)).contains(CORRECTED);
  }

  @Test
  void keeps_a_failure_when_an_answer_comes_after_it() {
    requests().record(requestOf(1, ANA, NOON));
    requests().recordEnd(idOf(1), TIMED_OUT);

    requests().recordEnd(idOf(1), answerOf(CORRECTED));

    assertThat(requests().findAnswer(READING)).isEmpty();
  }

  @Test
  void keeps_an_answer_when_a_failure_comes_after_it() {
    requests().record(requestOf(1, ANA, NOON));
    requests().recordEnd(idOf(1), answerOf(CORRECTED));

    requests().recordEnd(idOf(1), TIMED_OUT);

    assertThat(requests().findAnswer(READING)).contains(CORRECTED);
  }

  @Test
  void keeps_the_first_of_two_answers_to_one_request() {
    requests().record(requestOf(1, ANA, NOON));
    requests().recordEnd(idOf(1), answerOf(CORRECTED));

    requests().recordEnd(idOf(1), answerOf(new NaturalSentence()));

    assertThat(requests().findAnswer(READING)).contains(CORRECTED);
  }

  @Test
  void ignores_an_end_given_before_its_request_was_recorded() {
    requests().recordEnd(idOf(1), TIMED_OUT);
    requests().record(requestOf(1, ANA, NOON));

    requests().recordEnd(idOf(1), answerOf(CORRECTED));

    assertThat(requests().findAnswer(READING)).contains(CORRECTED);
  }

  @Test
  void leaves_another_open_request_to_be_answered_when_one_fails() {
    requests().record(requestOf(1, ANA, NOON));
    requests().record(requestOf(2, BRUNO, ONE));
    requests().recordEnd(idOf(1), TIMED_OUT);

    requests().recordEnd(idOf(2), answerOf(CORRECTED));

    assertThat(requests().findAnswer(READING)).contains(CORRECTED);
  }

  @Test
  void counts_the_requests_of_every_player_whatever_their_end() {
    Instant two = NOON.plus(Duration.ofHours(2));
    Instant three = NOON.plus(Duration.ofHours(3));
    requests().record(requestOf(1, ANA, ONE));
    requests().record(requestOf(2, BRUNO, two));
    requests().record(requestOf(3, ANA, three));
    requests().recordEnd(idOf(2), TIMED_OUT);
    requests().recordEnd(idOf(3), answerOf(CORRECTED));

    assertThat(requests().requestsAfter(NOON))
        .containsExactlyInAnyOrder(
            new CountedRequest(ANA, ONE),
            new CountedRequest(BRUNO, two),
            new CountedRequest(ANA, three));
  }

  @Test
  void counts_only_the_requests_strictly_after_the_instant() {
    Instant justAfter = NOON.plusMillis(1);
    requests().record(requestOf(1, ANA, NOON.minusMillis(1)));
    requests().record(requestOf(2, ANA, NOON));
    requests().record(requestOf(3, ANA, justAfter));

    assertThat(requests().requestsAfter(NOON)).containsExactly(new CountedRequest(ANA, justAfter));
  }

  private static UUID idOf(int number) {
    return new UUID(1, number);
  }

  private static FeedbackRequest requestOf(int number, PlayerId playerId, Instant askedAt) {
    return new FeedbackRequest(
        idOf(number), playerId, "home", OwnSentence.of("I go home."), askedAt);
  }

  private static FeedbackAnswer answerOf(SentenceFeedback feedback) {
    return new FeedbackAnswer(
        feedback, "openai/gpt-oss-120b", "sentence-feedback-1", "gpt-oss-120b-0805", 400, 100, 80);
  }
}
