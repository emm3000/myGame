package com.emm.mygame.backend.learning.feedback.infrastructure.http;

import com.emm.mygame.backend.learning.feedback.domain.FeedbackBudgetSpentException;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackException;
import com.emm.mygame.backend.learning.feedback.domain.OwnSentenceRefusedException;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackUnavailableException;
import com.emm.mygame.backend.platform.infrastructure.http.ApiError;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@RegisterReflectionForBinding({
  ApiError.class,
  FeedbackBudgetSpentResponse.class,
  OwnSentenceRefusedResponse.class
})
class FeedbackExceptionHandler {

  @ExceptionHandler
  ResponseEntity<Record> refuse(FeedbackException refusal) {
    return switch (refusal) {
      case FeedbackBudgetSpentException spent ->
          ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
              .body(FeedbackBudgetSpentResponse.from(spent.nextAt()));
      case OwnSentenceRefusedException refused ->
          ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
              .body(OwnSentenceRefusedResponse.from(refused.fault()));
      case SentenceFeedbackUnavailableException _ ->
          ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
              .body(new ApiError("SentenceFeedbackUnavailable"));
    };
  }
}
