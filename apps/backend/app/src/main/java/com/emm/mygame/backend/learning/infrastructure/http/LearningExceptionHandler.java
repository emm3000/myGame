package com.emm.mygame.backend.learning.infrastructure.http;

import com.emm.mygame.backend.learning.domain.LearningException;
import com.emm.mygame.backend.learning.domain.LessonAlreadyStudiedException;
import com.emm.mygame.backend.learning.domain.LessonNotFoundException;
import com.emm.mygame.backend.learning.domain.TextNotFoundException;
import com.emm.mygame.backend.platform.infrastructure.http.ApiError;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class LearningExceptionHandler {

  @ExceptionHandler
  ResponseEntity<ApiError> refuse(LearningException refusal) {
    return switch (refusal) {
      case LessonAlreadyStudiedException _ ->
          ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError("LessonAlreadyStudied"));
      case LessonNotFoundException _, TextNotFoundException _ -> ResponseEntity.notFound().build();
    };
  }
}
