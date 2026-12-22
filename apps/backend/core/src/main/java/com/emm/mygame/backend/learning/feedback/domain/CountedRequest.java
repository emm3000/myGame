package com.emm.mygame.backend.learning.feedback.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Instant;

public record CountedRequest(PlayerId playerId, Instant askedAt) {}
