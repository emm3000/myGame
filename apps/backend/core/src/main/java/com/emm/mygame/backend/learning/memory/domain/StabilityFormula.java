package com.emm.mygame.backend.learning.memory.domain;

record StabilityFormula(MemoryTerms terms) {

  private static final double LOWEST = 0.001;

  double first(MemoryRating rating) {
    double stability =
        switch (rating) {
          case AGAIN -> terms.parameter(0);
          case HARD -> terms.parameter(1);
          case GOOD -> terms.parameter(2);
          case EASY -> terms.parameter(3);
        };
    return clamped(stability);
  }

  double nextOnTheSameDay(RecalledMemory memory, MemoryRating rating) {
    double increase =
        StrictMath.pow(Math.E, terms.parameter(17) * (rating.grade() - 3 + terms.parameter(18)))
            * StrictMath.pow(memory.stability(), -terms.parameter(19));
    double boundedIncrease = rating == MemoryRating.AGAIN ? increase : Math.max(increase, 1);
    return clamped(memory.stability() * boundedIncrease);
  }

  double nextOnALaterDay(RecalledMemory memory, MemoryRating rating, double retrievability) {
    double stability =
        switch (rating) {
          case AGAIN -> afterForgetting(memory, retrievability);
          case HARD -> afterRecall(memory, retrievability, terms.parameter(15));
          case GOOD -> afterRecall(memory, retrievability, 1);
          case EASY -> afterRecall(memory, retrievability, terms.parameter(16));
        };
    return clamped(stability);
  }

  private double afterForgetting(RecalledMemory memory, double retrievability) {
    double longTerm =
        terms.parameter(11)
            * StrictMath.pow(memory.difficulty(), -terms.parameter(12))
            * (StrictMath.pow(memory.stability() + 1, terms.parameter(13)) - 1)
            * StrictMath.pow(Math.E, (1 - retrievability) * terms.parameter(14));
    double shortTerm =
        memory.stability() / StrictMath.pow(Math.E, terms.parameter(17) * terms.parameter(18));
    return Math.min(longTerm, shortTerm);
  }

  private double afterRecall(RecalledMemory memory, double retrievability, double ratingFactor) {
    return memory.stability()
        * (1
            + StrictMath.pow(Math.E, terms.parameter(8))
                * (11 - memory.difficulty())
                * StrictMath.pow(memory.stability(), -terms.parameter(9))
                * (StrictMath.pow(Math.E, (1 - retrievability) * terms.parameter(10)) - 1)
                * ratingFactor);
  }

  private static double clamped(double stability) {
    return Math.max(stability, LOWEST);
  }
}
