package com.emm.mygame.backend.learning.overview.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.learning.frames.infrastructure.http.KeepGoingSpanResponse;
import com.emm.mygame.backend.learning.frames.infrastructure.http.WordSupportResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.annotation.ReflectiveRuntimeHintsRegistrar;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;

class ReadLearnerSnapshotHintsTest {

  @ParameterizedTest
  @ValueSource(
      classes = {
        LearnerOverviewResponse.class,
        LearnerLessonResponse.class,
        LessonWordResponse.class,
        WordReadingResponse.class,
        KeepGoingSpanResponse.class,
        WordSupportResponse.class,
        TextTitleResponse.class,
        BandLineResponse.class,
        LearningResponse.class,
        RetainedWordsResponse.class,
        ReviewsStepResponse.class,
        ReviewFormatCountsResponse.class,
        LessonToStudyStepResponse.class,
        CaughtUpStepResponse.class
      })
  void the_native_executable_can_read_each_component_of_an_answer(Class<?> response) {
    var hints = new RuntimeHints();

    new ReflectiveRuntimeHintsRegistrar()
        .registerRuntimeHints(
            hints, ReadLearnerSnapshotController.class, LearnerOverviewAnswers.class);

    assertThat(response.getRecordComponents())
        .allSatisfy(component ->
            assertThat(
                    RuntimeHintsPredicates.reflection().onMethodInvocation(component.getAccessor()))
                .accepts(hints));
  }
}
