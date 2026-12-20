package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.AccountException;
import com.emm.mygame.backend.account.domain.TokenInvalidException;
import com.emm.mygame.backend.platform.infrastructure.http.ApiError;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class AccountExceptionHandler {

  @ExceptionHandler
  ResponseEntity<ApiError> refuse(AccountException refusal) {
    return switch (refusal) {
      case TokenInvalidException _ ->
          ResponseEntity.badRequest().body(new ApiError("TokenInvalid"));
    };
  }
}
