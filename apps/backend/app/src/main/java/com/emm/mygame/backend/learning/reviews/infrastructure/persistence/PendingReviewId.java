package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
record PendingReviewId(UUID playerId, String wordId) {}
