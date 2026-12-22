package com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;

public record AdmitSentenceFeedbackCommand(
    PlayerId playerId, String wordId, OwnSentence sentence) {}
