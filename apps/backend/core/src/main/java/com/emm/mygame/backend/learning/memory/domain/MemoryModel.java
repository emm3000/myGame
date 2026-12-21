package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;

public record MemoryModel(MemoryTerms terms) {

  public RecalledMemory firstMemoryOf(MemoryRating rating, Instant at) {
    return new RecalledMemory(
        new StabilityFormula(terms).first(rating),
        new DifficultyFormula(terms).first(rating),
        at,
        rating);
  }

  public RecalledMemory nextMemoryOf(RecalledMemory memory, MemoryRating rating, Instant at) {
    return new RecalledMemory(
        nextStabilityOf(memory, rating, at),
        new DifficultyFormula(terms).next(memory.difficulty(), rating),
        at,
        rating);
  }

  public double retrievabilityOf(RecalledMemory memory, Instant at) {
    long elapsedDays = Math.max(0, WholeDays.between(memory.lastReviewAt(), at));
    return ForgettingCurve.of(terms).retrievabilityAfter(elapsedDays, memory.stability());
  }

  private double nextStabilityOf(RecalledMemory memory, MemoryRating rating, Instant at) {
    var formula = new StabilityFormula(terms);
    boolean isSameDay = WholeDays.between(memory.lastReviewAt(), at) < 1;
    return isSameDay
        ? formula.nextOnTheSameDay(memory, rating)
        : formula.nextOnALaterDay(memory, rating, retrievabilityOf(memory, at));
  }
}
