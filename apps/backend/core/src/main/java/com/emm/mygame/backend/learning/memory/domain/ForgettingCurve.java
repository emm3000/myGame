package com.emm.mygame.backend.learning.memory.domain;

record ForgettingCurve(double decay, double factor) {

  private static final double RETRIEVABILITY_AT_STABILITY = 0.9;

  static ForgettingCurve of(MemoryTerms terms) {
    double decay = -terms.parameter(20);
    return new ForgettingCurve(decay, StrictMath.pow(RETRIEVABILITY_AT_STABILITY, 1 / decay) - 1);
  }

  double retrievabilityAfter(long elapsedDays, double stability) {
    return StrictMath.pow(1 + (factor * elapsedDays) / stability, decay);
  }

  double daysUntil(double retrievability, double stability) {
    return (stability / factor) * (StrictMath.pow(retrievability, 1 / decay) - 1);
  }
}
