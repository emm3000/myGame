package com.emm.mygame.backend.learning.retention.domain;

import java.time.Instant;

public record RetainedLesson(String lessonId, Instant retainedAt) {}
