package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.annotation.ReflectiveRuntimeHintsRegistrar;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;

class SubmitSentenceGradeHintsTest {

  @ParameterizedTest
  @ValueSource(
      classes = {
        SubmitSentenceGradeRequest.class,
        SubmitSentenceGradeResponse.class,
        CloseVerdictResponse.class,
        WrongVerdictResponse.class
      })
  void the_native_executable_can_read_each_component_of_a_grade(Class<?> wireRecord) {
    assertThat(wireRecord.getRecordComponents())
        .allSatisfy(component ->
            assertThat(
                    RuntimeHintsPredicates.reflection().onMethodInvocation(component.getAccessor()))
                .accepts(hints()));
  }

  @Test
  void the_native_executable_can_call_the_creator_of_a_grade() throws Exception {
    assertThat(
            RuntimeHintsPredicates.reflection()
                .onMethodInvocation(
                    WireSentenceGrade.class.getDeclaredMethod("read", String.class)))
        .accepts(hints());
  }

  private static RuntimeHints hints() {
    var hints = new RuntimeHints();
    new ReflectiveRuntimeHintsRegistrar()
        .registerRuntimeHints(hints, SubmitSentenceGradeController.class);
    return hints;
  }
}
