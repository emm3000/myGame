package com.emm.mygame.backend.learning.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.domain.LessonNotFoundException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

class LearningExceptionHandlerTest {

  @RestControllerAdvice
  static class CatchAllAdvice {

    @ExceptionHandler(Exception.class)
    ResponseEntity<Void> fail() {
      return ResponseEntity.internalServerError().build();
    }
  }

  @RestController
  static class UnknownLessonController {

    @GetMapping("/refuses-an-unknown-lesson")
    void refuse() {
      throw new LessonNotFoundException();
    }
  }

  @Test
  void answers_a_refusal_before_an_advice_registered_first_that_catches_every_exception() {
    MockMvcTester mvc =
        MockMvcTester.of(
            List.of(new UnknownLessonController()),
            server ->
                server
                    .setControllerAdvice(new CatchAllAdvice(), new LearningExceptionHandler())
                    .build());

    assertThat(mvc.get().uri("/refuses-an-unknown-lesson")).hasStatus(404);
  }
}
