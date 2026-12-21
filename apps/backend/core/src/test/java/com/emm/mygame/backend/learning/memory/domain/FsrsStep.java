package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;

record FsrsStep(
    MemoryRating rating,
    Instant reviewedAt,
    String state,
    Integer step,
    double stability,
    double difficulty,
    Instant dueAt,
    Instant retainedAt,
    Instant retrievabilityAt,
    double retrievability) {}
