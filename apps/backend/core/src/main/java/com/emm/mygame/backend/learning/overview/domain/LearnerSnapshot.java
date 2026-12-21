package com.emm.mygame.backend.learning.overview.domain;

import java.time.Instant;

public record LearnerSnapshot(StoredLearner learner, Instant readAt) {}
