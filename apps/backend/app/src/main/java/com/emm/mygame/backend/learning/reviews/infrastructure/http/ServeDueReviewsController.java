package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.reviews.application.serveduereviews.ServeDueReviews;
import com.emm.mygame.backend.learning.reviews.application.serveduereviews.ServeDueReviewsCommand;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RegisterReflectionForBinding({
  RecognitionReviewResponse.class,
  RecallReviewResponse.class,
  SentenceReviewResponse.class
})
class ServeDueReviewsController {

  private final ServeDueReviews serveDueReviews;

  ServeDueReviewsController(ServeDueReviews serveDueReviews) {
    this.serveDueReviews = serveDueReviews;
  }

  @GetMapping("/reviews")
  ServeDueReviewsResponse serveReviews(@AuthenticationPrincipal Session session) {
    return ServeDueReviewsResponse.from(
        serveDueReviews.execute(new ServeDueReviewsCommand(session.playerId())));
  }
}
