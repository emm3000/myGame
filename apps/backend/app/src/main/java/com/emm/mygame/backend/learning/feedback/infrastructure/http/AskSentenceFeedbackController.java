package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback.AdmitSentenceFeedback;
import com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback.AdmitSentenceFeedbackCommand;
import com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback.AdmittedRequest;
import com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback.FeedbackAdmission;
import com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback.StoredFeedback;
import com.emm.mygame.backend.learning.feedback.application.asksentencefeedback.AskSentenceFeedback;
import com.emm.mygame.backend.learning.feedback.application.asksentencefeedback.AskSentenceFeedbackCommand;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackAnswer;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackFailure;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequest;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentence;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackUnavailableException;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AskSentenceFeedbackController {

  private static final Logger LOG = LoggerFactory.getLogger(AskSentenceFeedbackController.class);

  private final AdmitSentenceFeedback admitSentenceFeedback;
  private final AskSentenceFeedback askSentenceFeedback;

  AskSentenceFeedbackController(
      AdmitSentenceFeedback admitSentenceFeedback, AskSentenceFeedback askSentenceFeedback) {
    this.admitSentenceFeedback = admitSentenceFeedback;
    this.askSentenceFeedback = askSentenceFeedback;
  }

  @PostMapping("/sentence-feedback")
  AskSentenceFeedbackResponse ask(
      @AuthenticationPrincipal Session session,
      @Valid @RequestBody AskSentenceFeedbackRequest request) {
    FeedbackAdmission admission =
        admitSentenceFeedback.execute(
            new AdmitSentenceFeedbackCommand(
                session.playerId(), request.wordId(), OwnSentence.of(request.sentence())));
    return AskSentenceFeedbackResponse.from(
        switch (admission) {
          case StoredFeedback stored -> stored.feedback();
          case AdmittedRequest admitted -> askService(admitted.request());
        });
  }

  private SentenceFeedback askService(FeedbackRequest request) {
    return switch (askSentenceFeedback.execute(new AskSentenceFeedbackCommand(request))) {
      case FeedbackAnswer answer -> answer.feedback();
      case FeedbackFailure failure -> {
        LOG.warn("sentence feedback failed: {}", failure.name());
        throw new SentenceFeedbackUnavailableException();
      }
    };
  }
}
