package com.emm.mygame.backend.placement.application.answerplacement;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.placement.domain.PlacementAnswers;

public record AnswerPlacementCommand(PlayerId playerId, Band band, PlacementAnswers answers) {}
