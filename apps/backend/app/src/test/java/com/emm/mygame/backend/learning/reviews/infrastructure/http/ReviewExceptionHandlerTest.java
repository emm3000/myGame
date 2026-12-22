package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.reviews.domain.FrameNotShownException;
import com.emm.mygame.backend.learning.reviews.domain.HintOnRecognitionException;
import com.emm.mygame.backend.learning.reviews.domain.NoSentenceToGradeException;
import com.emm.mygame.backend.learning.reviews.domain.ReviewException;
import com.emm.mygame.backend.learning.reviews.domain.ReviewNotDueException;
import com.emm.mygame.backend.learning.reviews.domain.SentenceAwaitingGradeException;
import com.emm.mygame.backend.learning.reviews.domain.UnknownChoiceException;
import com.emm.mygame.backend.learning.reviews.domain.UnknownWordException;
import com.emm.mygame.backend.learning.reviews.domain.WordNotHeldException;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

class ReviewExceptionHandlerTest {

  @RestControllerAdvice
  static class CatchAllAdvice {

    @ExceptionHandler(Exception.class)
    ResponseEntity<Void> fail() {
      return ResponseEntity.internalServerError().build();
    }
  }

  @RestController
  static class RefusingController {

    private final ReviewException refusal;

    RefusingController(ReviewException refusal) {
      this.refusal = refusal;
    }

    @PostMapping("/refuses-a-review")
    void refuse() {
      throw refusal;
    }
  }

  @ParameterizedTest
  @MethodSource("refusalsWithTheirKind")
  void answers_a_refusal_with_409_and_its_kind_alone(ReviewException refusal, String kind) {
    MockMvcTester mvc = mvcRefusingWith(refusal, new ReviewExceptionHandler());

    assertThat(mvc.post().uri("/refuses-a-review"))
        .hasStatus(409)
        .bodyJson()
        .isStrictlyEqualTo("{\"kind\":\"" + kind + "\"}");
  }

  @ParameterizedTest
  @MethodSource("refusalsWithTheirKind")
  void a_refusal_carries_no_message(ReviewException refusal) {
    assertThat(refusal).hasMessage(null);
  }

  @Test
  void answers_a_refusal_before_an_advice_registered_first_that_catches_every_exception() {
    MockMvcTester mvc =
        mvcRefusingWith(
            new WordNotHeldException(), new CatchAllAdvice(), new ReviewExceptionHandler());

    assertThat(mvc.post().uri("/refuses-a-review")).hasStatus(409);
  }

  private static MockMvcTester mvcRefusingWith(ReviewException refusal, Object... advices) {
    return MockMvcTester.of(
        List.of(new RefusingController(refusal)),
        server -> server.setControllerAdvice(advices).build());
  }

  private static Stream<Arguments> refusalsWithTheirKind() {
    return Stream.of(
        Arguments.of(new FrameNotShownException(), "FrameNotShown"),
        Arguments.of(new HintOnRecognitionException(), "HintOnRecognition"),
        Arguments.of(new NoSentenceToGradeException(), "NoSentenceToGrade"),
        Arguments.of(new ReviewNotDueException(Instant.EPOCH), "ReviewNotDue"),
        Arguments.of(new SentenceAwaitingGradeException(), "SentenceAwaitingGrade"),
        Arguments.of(new UnknownChoiceException(), "UnknownChoice"),
        Arguments.of(new UnknownWordException(), "UnknownWord"),
        Arguments.of(new WordNotHeldException(), "WordNotHeld"));
  }
}
