package com.emm.mygame.backend.learning.memory.domain;

import java.util.List;

public record MemoryTerms(
    List<Double> parameters,
    double desiredRetention,
    List<Integer> learningStepsSeconds,
    List<Integer> relearningStepsSeconds,
    int maximumIntervalDays) {

  private static final int PARAMETER_COUNT = 21;

  public static final MemoryTerms DEFAULT =
      new MemoryTerms(
          List.of(
              0.212, 1.2931, 2.3065, 8.2956, 6.4133, 0.8334, 3.0194, 0.001, 1.8722, 0.1666, 0.796,
              1.4835, 0.0614, 0.2629, 1.6483, 0.6014, 1.8729, 0.5425, 0.0912, 0.0658, 0.1542),
          0.9,
          List.of(60, 600),
          List.of(600),
          36_500);

  public MemoryTerms {
    parameters = List.copyOf(parameters);
    learningStepsSeconds = List.copyOf(learningStepsSeconds);
    relearningStepsSeconds = List.copyOf(relearningStepsSeconds);
    if (parameters.size() != PARAMETER_COUNT) {
      throw new IllegalArgumentException("FSRS takes 21 parameters, not " + parameters.size());
    }
  }

  double parameter(int index) {
    return parameters.get(index);
  }
}
