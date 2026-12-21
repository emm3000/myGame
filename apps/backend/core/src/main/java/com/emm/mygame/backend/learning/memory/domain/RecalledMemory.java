package com.emm.mygame.backend.learning.memory.domain;

import java.time.Instant;

public record RecalledMemory(double stability, double difficulty, Instant lastReviewAt) {}
