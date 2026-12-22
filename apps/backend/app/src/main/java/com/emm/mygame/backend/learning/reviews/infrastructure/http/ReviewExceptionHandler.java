package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.reviews.domain.FrameNotShownException;
import com.emm.mygame.backend.learning.reviews.domain.HintOnRecognitionException;
import com.emm.mygame.backend.learning.reviews.domain.NoSentenceToGradeException;
import com.emm.mygame.backend.learning.reviews.domain.ReviewException;
import com.emm.mygame.backend.learning.reviews.domain.ReviewNotDueException;
import com.emm.mygame.backend.learning.reviews.domain.SentenceAwaitingGradeException;
import com.emm.mygame.backend.learning.reviews.domain.UnknownChoiceException;
import com.emm.mygame.backend.learning.reviews.domain.UnknownWordException;
import com.emm.mygame.backend.learning.reviews.domain.WordNotHeldException;
import com.emm.mygame.backend.platform.infrastructure.http.ApiError;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class ReviewExceptionHandler {

  @ExceptionHandler
  ResponseEntity<ApiError> refuse(ReviewException refusal) {
    return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(kindOf(refusal)));
  }

  private static String kindOf(ReviewException refusal) {
    return switch (refusal) {
      case FrameNotShownException _ -> "FrameNotShown";
      case HintOnRecognitionException _ -> "HintOnRecognition";
      case NoSentenceToGradeException _ -> "NoSentenceToGrade";
      case ReviewNotDueException _ -> "ReviewNotDue";
      case SentenceAwaitingGradeException _ -> "SentenceAwaitingGrade";
      case UnknownChoiceException _ -> "UnknownChoice";
      case UnknownWordException _ -> "UnknownWord";
      case WordNotHeldException _ -> "WordNotHeld";
    };
  }
}
