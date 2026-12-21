package com.emm.mygame.backend.account.infrastructure.http;

import com.emm.mygame.backend.account.domain.AccountException;
import com.emm.mygame.backend.account.domain.EmailTakenException;
import com.emm.mygame.backend.account.domain.InvalidCredentialsException;
import com.emm.mygame.backend.account.domain.MailNotSentException;
import com.emm.mygame.backend.account.domain.MalformedEmailException;
import com.emm.mygame.backend.account.domain.TokenInvalidException;
import com.emm.mygame.backend.account.domain.WeakPasswordException;
import com.emm.mygame.backend.platform.infrastructure.http.ApiError;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class AccountExceptionHandler {

  @ExceptionHandler
  ResponseEntity<ApiError> refuse(AccountException refusal) {
    return switch (refusal) {
      case EmailTakenException _ ->
          ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError("EmailTaken"));
      case InvalidCredentialsException _ -> invalidCredentials();
      case MailNotSentException _ ->
          ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(new ApiError("MailNotSent"));
      case MalformedEmailException _ ->
          ResponseEntity.badRequest().body(new ApiError("MalformedEmail"));
      case TokenInvalidException _ ->
          ResponseEntity.badRequest().body(new ApiError("TokenInvalid"));
      case WeakPasswordException _ ->
          ResponseEntity.badRequest().body(new ApiError("WeakPassword"));
    };
  }

  static ResponseEntity<ApiError> invalidCredentials() {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError("InvalidCredentials"));
  }
}
