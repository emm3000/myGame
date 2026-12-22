package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.reviews.application.submitsentencegrade.SubmitSentenceGrade;
import com.emm.mygame.backend.learning.reviews.application.submitsentencegrade.SubmitSentenceGradeCommand;
import jakarta.validation.Valid;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RegisterReflectionForBinding({CloseVerdictResponse.class, WrongVerdictResponse.class})
class SubmitSentenceGradeController {

  private final SubmitSentenceGrade submitSentenceGrade;

  SubmitSentenceGradeController(SubmitSentenceGrade submitSentenceGrade) {
    this.submitSentenceGrade = submitSentenceGrade;
  }

  @PostMapping("/reviews/{wordId}/grade")
  SubmitSentenceGradeResponse submitGrade(
      @PathVariable String wordId,
      @AuthenticationPrincipal Session session,
      @Valid @RequestBody SubmitSentenceGradeRequest request) {
    return SubmitSentenceGradeResponse.of(
        submitSentenceGrade.execute(
            new SubmitSentenceGradeCommand(session.playerId(), wordId, request.grade().toGrade())));
  }
}
