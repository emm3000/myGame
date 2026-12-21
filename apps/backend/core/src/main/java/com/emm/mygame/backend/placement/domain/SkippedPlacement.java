package com.emm.mygame.backend.placement.domain;

import java.time.Instant;

public record SkippedPlacement(Instant skippedAt) implements Placement {}
