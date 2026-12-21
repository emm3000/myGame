package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.platform.infrastructure.http.ApiError;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = {SignInController.class, NativeSignInController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
class MalformedSignInHandler {

  @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentNotValidException.class})
  ResponseEntity<ApiError> refuse() {
    return AccountExceptionHandler.invalidCredentials();
  }
}
