package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.platform.infrastructure.http.ApiError;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.annotation.ReflectiveRuntimeHintsRegistrar;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;

class AskSentenceFeedbackHintsTest {

  @ParameterizedTest
  @ValueSource(
      classes = {
        ApiError.class,
        AskSentenceFeedbackRequest.class,
        AskSentenceFeedbackResponse.class,
        FeedbackBudgetSpentResponse.class,
        FeedbackBudgetSpentResponse.Params.class,
        OwnSentenceRefusedResponse.class,
        OwnSentenceRefusedResponse.Params.class
      })
  void the_native_executable_can_read_each_component_of_the_wire(Class<?> wireRecord) {
    var hints = new RuntimeHints();

    new ReflectiveRuntimeHintsRegistrar()
        .registerRuntimeHints(
            hints, AskSentenceFeedbackController.class, FeedbackExceptionHandler.class);

    assertThat(wireRecord.getRecordComponents())
        .allSatisfy(component ->
            assertThat(
                    RuntimeHintsPredicates.reflection().onMethodInvocation(component.getAccessor()))
                .accepts(hints));
  }
}
