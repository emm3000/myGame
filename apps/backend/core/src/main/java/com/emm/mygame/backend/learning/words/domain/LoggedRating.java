package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import java.time.Instant;

public record LoggedRating(MemoryRating rating, Instant reviewedAt) {}
