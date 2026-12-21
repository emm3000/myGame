package com.emm.mygame.backend.learning.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.annotation.ReflectiveRuntimeHintsRegistrar;
import org.springframework.aot.hint.predicate.RuntimeHintsPredicates;

class LearnerReaderHintsTest {

  @ParameterizedTest
  @ValueSource(
      classes = {AggregatedCard.class, AggregatedBandStart.class, AggregatedPlacementScore.class})
  void the_native_executable_can_build_each_record_an_aggregate_fills(Class<?> aggregated) {
    var hints = new RuntimeHints();

    new ReflectiveRuntimeHintsRegistrar().registerRuntimeHints(hints, LearnerReaderAdapter.class);

    assertThat(
            RuntimeHintsPredicates.reflection()
                .onConstructorInvocation(aggregated.getDeclaredConstructors()[0]))
        .accepts(hints);
  }
}
