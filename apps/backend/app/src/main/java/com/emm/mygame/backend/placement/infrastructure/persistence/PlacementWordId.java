package com.emm.mygame.backend.placement.infrastructure.persistence;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
record PlacementWordId(UUID playerId, int band, int position) {}
