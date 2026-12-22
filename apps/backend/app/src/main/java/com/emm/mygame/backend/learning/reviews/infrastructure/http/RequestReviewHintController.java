package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.reviews.application.requestreviewhint.RequestReviewHint;
import com.emm.mygame.backend.learning.reviews.application.requestreviewhint.RequestReviewHintCommand;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class RequestReviewHintController {

  private final RequestReviewHint requestReviewHint;

  RequestReviewHintController(RequestReviewHint requestReviewHint) {
    this.requestReviewHint = requestReviewHint;
  }

  @PostMapping("/reviews/{wordId}/hint")
  ReviewHintResponse requestHint(
      @PathVariable String wordId, @AuthenticationPrincipal Session session) {
    return ReviewHintResponse.of(
        requestReviewHint.execute(new RequestReviewHintCommand(session.playerId(), wordId)));
  }
}
