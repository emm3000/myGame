package com.emm.mygame.backend.learning.memory.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.withinPercentage;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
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
  void every_chain_is_printed_with_its_steps() {
    assertThat(CASES.chains())
        .allSatisfy(chain -> assertThat(chain.steps()).as(chain.name()).isNotEmpty());
  }

  @Test
  void every_step_gives_the_printed_state() {
    assertEveryStepEquals("state", FsrsStep::state, ReplayedStep::state);
  }

  @Test
  void every_step_gives_the_printed_step() {
    assertEveryStepEquals(
        "step", printed -> Optional.ofNullable(printed.step()), ReplayedStep::step);
  }

  @Test
  void every_step_gives_the_printed_due_instant() {
    assertEveryStepEquals("due instant", FsrsStep::dueAt, ReplayedStep::dueAt);
  }

  @Test
  void every_step_gives_the_printed_retained_instant() {
    assertEveryStepEquals(
        "retained instant",
        printed -> Optional.ofNullable(printed.retainedAt()),
        replayed -> replayed.card().retainedAt());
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

  private static void assertEveryStepEquals(
      String quantity, Function<FsrsStep, Object> printed, Function<ReplayedStep, Object> actual) {
    for (ReplayedStep step : replayedSteps()) {
      assertThat(actual.apply(step))
          .as("%s of %s at %s", quantity, step.chainName(), step.printed().reviewedAt())
          .isEqualTo(printed.apply(step.printed()));
    }
  }

  private static List<ReplayedStep> replayedSteps() {
    return CASES.chains().stream().flatMap(chain -> ReplayedStep.of(chain).stream()).toList();
  }

  private static void assertEveryStepGives(
      String quantity, ToDoubleFunction<FsrsStep> printed, ToDoubleFunction<ReplayedStep> actual) {
    List<ReplayedStep> steps = replayedSteps();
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
