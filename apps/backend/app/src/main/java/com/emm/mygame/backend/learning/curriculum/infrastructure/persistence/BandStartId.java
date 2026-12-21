package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
record BandStartId(UUID playerId, int band) {}
