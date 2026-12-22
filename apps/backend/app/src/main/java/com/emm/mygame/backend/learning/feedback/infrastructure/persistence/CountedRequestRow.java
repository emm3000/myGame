package com.emm.mygame.backend.learning.feedback.infrastructure.persistence;

import java.time.Instant;
import java.util.UUID;

record CountedRequestRow(UUID playerId, Instant askedAt) {}
