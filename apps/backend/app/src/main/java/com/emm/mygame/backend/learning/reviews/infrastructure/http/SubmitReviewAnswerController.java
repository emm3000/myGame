package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.SubmitReviewAnswer;
import com.emm.mygame.backend.learning.reviews.application.submitreviewanswer.SubmitReviewAnswerCommand;
import jakarta.validation.Valid;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RegisterReflectionForBinding({
  ComparisonVerdictResponse.class,
  CorrectVerdictResponse.class,
  NearMissVerdictResponse.class,
  WrongVerdictResponse.class
})
class SubmitReviewAnswerController {

  private final SubmitReviewAnswer submitReviewAnswer;

  SubmitReviewAnswerController(SubmitReviewAnswer submitReviewAnswer) {
    this.submitReviewAnswer = submitReviewAnswer;
  }

  @PostMapping("/reviews/{wordId}/answer")
  SubmitReviewAnswerResponse submitAnswer(
      @PathVariable String wordId,
      @AuthenticationPrincipal Session session,
      @Valid @RequestBody SubmitReviewAnswerRequest request) {
    return SubmitReviewAnswerResponse.of(
        submitReviewAnswer.execute(
            new SubmitReviewAnswerCommand(session.playerId(), wordId, request.answer())));
  }
}
