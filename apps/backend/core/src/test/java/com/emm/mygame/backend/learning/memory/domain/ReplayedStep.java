package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

record ReplayedStep(
    String chainName, FsrsStep printed, RecalledMemory memory, double retrievability) {

  static List<ReplayedStep> of(FsrsChain chain) {
    var model = new MemoryModel(chain.terms());
    List<ReplayedStep> replayed = new ArrayList<>();
    for (FsrsStep printed : chain.steps()) {
      RecalledMemory memory = memoryAfter(replayed, printed, model);
      double retrievability = model.retrievabilityOf(memory, printed.retrievabilityAt());
      replayed.add(new ReplayedStep(chain.name(), printed, memory, retrievability));
    }
    return List.copyOf(replayed);
  }

  private static RecalledMemory memoryAfter(
      List<ReplayedStep> replayed, FsrsStep printed, MemoryModel model) {
    Instant at = printed.reviewedAt();
    return replayed.isEmpty()
        ? model.firstMemoryOf(printed.rating(), at)
        : model.nextMemoryOf(replayed.getLast().memory(), printed.rating(), at);
  }
}
