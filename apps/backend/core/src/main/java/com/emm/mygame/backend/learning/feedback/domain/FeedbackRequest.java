package com.emm.mygame.backend.learning.feedback.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Instant;
import java.util.UUID;

public record FeedbackRequest(
    UUID id, PlayerId playerId, String wordId, OwnSentence sentence, Instant askedAt) {}
