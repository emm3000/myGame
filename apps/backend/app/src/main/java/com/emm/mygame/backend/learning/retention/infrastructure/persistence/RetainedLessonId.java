package com.emm.mygame.backend.learning.retention.infrastructure.persistence;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
record RetainedLessonId(UUID playerId, String lessonId) {}
