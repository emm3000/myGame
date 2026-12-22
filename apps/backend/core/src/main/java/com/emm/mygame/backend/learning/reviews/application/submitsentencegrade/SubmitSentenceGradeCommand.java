package com.emm.mygame.backend.learning.reviews.application.submitsentencegrade;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.reviews.domain.SentenceGrade;

public record SubmitSentenceGradeCommand(PlayerId playerId, String wordId, SentenceGrade grade) {}
