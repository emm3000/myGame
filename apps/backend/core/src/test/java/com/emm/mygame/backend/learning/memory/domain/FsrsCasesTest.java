package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.withinPercentage;

import java.util.List;
import java.util.function.ToDoubleFunction;
import org.junit.jupiter.api.Test;

class FsrsCasesTest {

  private static final double TOLERANCE_PERCENT = 1e-10;
  private static final FsrsCases CASES = FsrsCases.printed();

  @Test
  void the_chain_of_an_initial_difficulty_over_10_carries_its_own_terms() {
    assertThat(CASES.chain("an initial difficulty over 10").terms().parameter(4)).isEqualTo(12);
  }

  @Test
  void every_step_gives_the_printed_stability() {
    assertEveryStepGives(
        "stability", FsrsStep::stability, replayed -> replayed.memory().stability());
  }

  @Test
  void every_step_gives_the_printed_difficulty() {
    assertEveryStepGives(
        "difficulty", FsrsStep::difficulty, replayed -> replayed.memory().difficulty());
  }

  @Test
  void every_step_gives_the_printed_retrievability() {
    assertEveryStepGives("retrievability", FsrsStep::retrievability, ReplayedStep::retrievability);
  }

  private static void assertEveryStepGives(
      String quantity, ToDoubleFunction<FsrsStep> printed, ToDoubleFunction<ReplayedStep> actual) {
    List<ReplayedStep> steps =
        CASES.chains().stream().flatMap(chain -> ReplayedStep.of(chain).stream()).toList();
    double largestRelativeError =
        steps.stream()
            .mapToDouble(step -> {
              double expected = printed.applyAsDouble(step.printed());
              return Math.abs(actual.applyAsDouble(step) - expected) / expected;
            })
            .max()
            .orElseThrow();
    System.out.printf(
        "largest relative error of %s over %d steps: %s%n",
        quantity, steps.size(), largestRelativeError);
    assertThat(steps)
        .allSatisfy(step ->
            assertThat(actual.applyAsDouble(step))
                .as("%s of %s at %s", quantity, step.chainName(), step.printed().reviewedAt())
                .isCloseTo(
                    printed.applyAsDouble(step.printed()), withinPercentage(TOLERANCE_PERCENT)));
  }
}
