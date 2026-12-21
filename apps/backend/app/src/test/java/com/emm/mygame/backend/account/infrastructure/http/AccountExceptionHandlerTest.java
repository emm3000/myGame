package com.emm.mygame.backend.account.infrastructure.http;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.application.verifyemail.VerifyEmail;
import com.emm.mygame.backend.account.domain.EmailTakenException;
import com.emm.mygame.backend.account.domain.InMemoryAccountTokenRepository;
import com.emm.mygame.backend.account.domain.InMemoryPlayerRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

class AccountExceptionHandlerTest {

  @RestControllerAdvice
  static class CatchAllAdvice {

    @ExceptionHandler(Exception.class)
    ResponseEntity<Void> fail() {
      return ResponseEntity.internalServerError().build();
    }
  }

  @RestController
  static class EmailTakenController {

    @PostMapping("/refuses-a-taken-email")
    void refuse() {
      throw new EmailTakenException();
    }
  }

  @Test
  void answers_a_taken_email_with_409_and_its_kind_alone() {
    MockMvcTester mvc =
        MockMvcTester.of(
            List.of(new EmailTakenController()),
            server -> server.setControllerAdvice(new AccountExceptionHandler()).build());

    assertThat(mvc.post().uri("/refuses-a-taken-email"))
        .hasStatus(409)
        .bodyJson()
        .isStrictlyEqualTo("{\"kind\":\"EmailTaken\"}");
  }

  @Test
  void answers_a_refusal_before_an_advice_registered_first_that_catches_every_exception() {
    var refusesEveryToken =
        new VerifyEmail(
            new InMemoryAccountTokenRepository(),
            new InMemoryPlayerRepository(),
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
    MockMvcTester mvc =
        MockMvcTester.of(
            List.of(new VerifyEmailController(refusesEveryToken)),
            server ->
                server
                    .setControllerAdvice(new CatchAllAdvice(), new AccountExceptionHandler())
                    .build());

    assertThat(
            mvc.post()
                .uri("/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"a-token-nobody-was-sent\"}"))
        .hasStatus(400);
  }
}
