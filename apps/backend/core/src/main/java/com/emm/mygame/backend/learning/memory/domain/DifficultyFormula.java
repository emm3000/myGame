package com.emm.mygame.backend.learning.memory.domain;

record DifficultyFormula(MemoryTerms terms) {

  private static final double LOWEST = 1;
  private static final double HIGHEST = 10;

  double first(MemoryRating rating) {
    return clamped(unclampedFirst(rating));
  }

  double next(double difficulty, MemoryRating rating) {
    double delta = -(terms.parameter(6) * (rating.grade() - 3));
    double damped = difficulty + ((10 - difficulty) * delta) / 9;
    double easy = unclampedFirst(MemoryRating.EASY);
    return clamped(terms.parameter(7) * easy + (1 - terms.parameter(7)) * damped);
  }

  private double unclampedFirst(MemoryRating rating) {
    return terms.parameter(4)
        - StrictMath.pow(Math.E, terms.parameter(5) * (rating.grade() - 1))
        + 1;
  }

  private static double clamped(double difficulty) {
    return Math.min(Math.max(difficulty, LOWEST), HIGHEST);
  }
}
