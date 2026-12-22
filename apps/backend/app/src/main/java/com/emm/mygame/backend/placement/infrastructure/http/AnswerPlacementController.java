package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.placement.application.answerplacement.AnswerPlacement;
import com.emm.mygame.backend.placement.application.answerplacement.AnswerPlacementCommand;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AnswerPlacementController {

  private final AnswerPlacement answerPlacement;

  AnswerPlacementController(AnswerPlacement answerPlacement) {
    this.answerPlacement = answerPlacement;
  }

  @PostMapping("/placement/answers")
  PlacementResponse answer(
      @AuthenticationPrincipal Session session,
      @Valid @RequestBody AnswerPlacementRequest request) {
    return PlacementResponse.of(
        answerPlacement.execute(
            new AnswerPlacementCommand(
                session.playerId(), WireBand.toBand(request.band()), request.toAnswers())));
  }
}
