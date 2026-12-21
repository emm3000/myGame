package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import java.time.Instant;

public record PlacementScore(Band band, int score, Instant takenAt) {}
