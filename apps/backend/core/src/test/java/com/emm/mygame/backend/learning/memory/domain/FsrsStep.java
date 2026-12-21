package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;

record FsrsStep(
    MemoryRating rating,
    Instant reviewedAt,
    double stability,
    double difficulty,
    Instant retrievabilityAt,
    double retrievability) {}
