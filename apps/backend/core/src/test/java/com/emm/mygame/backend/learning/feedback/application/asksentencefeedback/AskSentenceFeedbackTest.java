package com.emm.mygame.backend.learning.feedback.application.asksentencefeedback;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.feedback.domain.CorrectedSentence;
import com.emm.mygame.backend.learning.feedback.domain.CountedRequest;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackAnswer;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackEnd;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackFailure;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequest;
import com.emm.mygame.backend.learning.feedback.domain.InMemoryFeedbackRequestRepository;
import com.emm.mygame.backend.learning.feedback.domain.InMemorySentenceFeedbackService;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AskSentenceFeedbackTest {

  private static final PlayerId ANA = new PlayerId(new UUID(0, 1));
  private static final Instant ASKED_AT = Instant.parse("2026-12-04T12:00:00Z");
  private static final SentenceFeedback CORRECTED = new CorrectedSentence("I am going home.");
  private static final FeedbackEnd ANSWERED =
      new FeedbackAnswer(CORRECTED, "model", "prompt", "served", 400, 100, 80);
  private static final FeedbackEnd TIMED_OUT = new FeedbackFailure("TimedOut");

  private final FeedbackRequest admitted =
      new FeedbackRequest(new UUID(0, 7), ANA, "home", OwnSentence.of("I going home."), ASKED_AT);
  private final InMemoryFeedbackRequestRepository requests =
      new InMemoryFeedbackRequestRepository();

  @BeforeEach
  void record_the_admitted_request() {
    requests.record(admitted);
  }

  @Test
  void the_answer_of_the_service_is_the_end_of_the_request() {
    assertThat(askServiceThatEndsWith(ANSWERED)).isEqualTo(ANSWERED);
  }

  @Test
  void the_answer_of_the_service_is_stored() {
    askServiceThatEndsWith(ANSWERED);

    assertThat(requests.findAnswer(admitted.sentence().reading())).contains(CORRECTED);
  }

  @Test
  void a_failure_of_the_service_is_the_end_of_the_request() {
    assertThat(askServiceThatEndsWith(TIMED_OUT)).isEqualTo(TIMED_OUT);
  }

  @Test
  void a_failure_of_the_service_is_the_stored_end_no_later_answer_replaces() {
    askServiceThatEndsWith(TIMED_OUT);

    requests.recordEnd(admitted.id(), ANSWERED);

    assertThat(requests.findAnswer(admitted.sentence().reading())).isEmpty();
  }

  @Test
  void a_request_whose_service_failed_is_still_counted() {
    askServiceThatEndsWith(TIMED_OUT);

    assertThat(requests.requestsAfter(Instant.EPOCH))
        .containsExactly(new CountedRequest(ANA, ASKED_AT));
  }

  private FeedbackEnd askServiceThatEndsWith(FeedbackEnd end) {
    return new AskSentenceFeedback(new InMemorySentenceFeedbackService(end), requests)
        .execute(new AskSentenceFeedbackCommand(admitted));
  }
}
