package com.emm.mygame.backend.platform.infrastructure.http;

import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
class SpringMvcExceptionHandler {

  @ExceptionHandler({NoResourceFoundException.class, HttpRequestMethodNotSupportedException.class})
  ResponseEntity<String> notFound() {
    return HonoAnswers.notFound();
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<String> serverFailure() {
    return HonoAnswers.serverFailure();
  }
}
