package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.feedback.domain.FeedbackBudgetSpentException;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackException;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentenceFault;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentenceRefusedException;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackUnavailableException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

class FeedbackExceptionHandlerTest {

  @RestControllerAdvice
  static class CatchAllAdvice {

    @ExceptionHandler(Exception.class)
    ResponseEntity<Void> fail() {
      return ResponseEntity.internalServerError().build();
    }
  }

  @RestController
  static class RefusingController {

    private final FeedbackException refusal;

    RefusingController(FeedbackException refusal) {
      this.refusal = refusal;
    }

    @PostMapping("/refuses-feedback")
    void refuse() {
      throw refusal;
    }
  }

  @ParameterizedTest
  @CsvSource({"BLANK, blank", "TOO_LONG, tooLong", "NO_LETTER, noLetter", "NOT_LATIN, notLatin"})
  void answers_a_refused_sentence_with_422_and_its_fault(OwnSentenceFault fault, String wireFault) {
    assertRefused(
        new OwnSentenceRefusedException(fault),
        422,
        "{\"kind\":\"OwnSentenceRefused\",\"params\":{\"fault\":\"" + wireFault + "\"}}");
  }

  @Test
  void answers_a_spent_budget_with_429_and_the_instant_the_next_opens_to_the_millisecond() {
    assertRefused(
        new FeedbackBudgetSpentException(Instant.parse("2026-12-09T10:00:00.120987Z")),
        429,
        """
        {"kind":"FeedbackBudgetSpent","params":{"nextAt":"2026-12-09T10:00:00.120Z"}}
        """);
  }

  @Test
  void answers_a_sentence_that_was_not_checked_with_503_and_no_params() {
    assertRefused(
        new SentenceFeedbackUnavailableException(),
        503,
        "{\"kind\":\"SentenceFeedbackUnavailable\"}");
  }

  private static void assertRefused(FeedbackException refusal, int status, String body) {
    MockMvcTester mvc =
        MockMvcTester.of(
            List.of(new RefusingController(refusal)),
            server ->
                server
                    .setControllerAdvice(new CatchAllAdvice(), new FeedbackExceptionHandler())
                    .build());

    assertThat(mvc.post().uri("/refuses-feedback"))
        .hasStatus(status)
        .bodyJson()
        .isStrictlyEqualTo(body);
  }
}
