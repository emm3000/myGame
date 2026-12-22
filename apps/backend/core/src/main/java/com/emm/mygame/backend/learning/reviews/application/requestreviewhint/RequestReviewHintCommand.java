package com.emm.mygame.backend.learning.reviews.application.requestreviewhint;

import com.emm.mygame.backend.account.domain.PlayerId;

public record RequestReviewHintCommand(PlayerId playerId, String wordId) {}
