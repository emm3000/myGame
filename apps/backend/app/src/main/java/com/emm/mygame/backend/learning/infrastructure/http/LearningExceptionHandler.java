package com.emm.mygame.backend.learning.infrastructure.http;

import com.emm.mygame.backend.learning.domain.LearningException;
import com.emm.mygame.backend.learning.domain.LessonNotFoundException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class LearningExceptionHandler {

  @ExceptionHandler
  ResponseEntity<Void> refuse(LearningException refusal) {
    return switch (refusal) {
      case LessonNotFoundException _ -> ResponseEntity.notFound().build();
    };
  }
}
