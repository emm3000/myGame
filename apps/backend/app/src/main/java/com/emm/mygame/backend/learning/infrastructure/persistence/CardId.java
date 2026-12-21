package com.emm.mygame.backend.learning.infrastructure.persistence;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
record CardId(UUID playerId, String wordId) {}
