package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.annotation.ReflectiveRuntimeHintsRegistrar;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;

class SubmitReviewAnswerHintsTest {

  @ParameterizedTest
  @ValueSource(
      classes = {
        SubmitReviewAnswerResponse.class,
        ComparisonVerdictResponse.class,
        ComparedFrameSpanResponse.class,
        ComparedTypedSpanResponse.class,
        CorrectVerdictResponse.class,
        NearMissVerdictResponse.class,
        WrongVerdictResponse.class,
        RetainedLessonResponse.class
      })
  void the_native_executable_can_read_each_component_of_an_answer(Class<?> response) {
    var hints = new RuntimeHints();

    new ReflectiveRuntimeHintsRegistrar()
        .registerRuntimeHints(hints, SubmitReviewAnswerController.class);

    assertThat(response.getRecordComponents())
        .allSatisfy(component ->
            assertThat(
                    RuntimeHintsPredicates.reflection().onMethodInvocation(component.getAccessor()))
                .accepts(hints));
  }
}
