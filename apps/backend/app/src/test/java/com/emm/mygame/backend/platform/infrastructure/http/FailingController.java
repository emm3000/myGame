package com.emm.mygame.backend.platform.infrastructure.http;

import jakarta.persistence.EntityManager;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@TestComponent
@RestController
class FailingController {

  static final String MESSAGE = "a handler failed for ana@example.com";

  record UnwritableAnswer(String email) {

    @Override
    public String email() {
      throw new IllegalStateException(MESSAGE);
    }
  }

  private final EntityManager entityManager;

  FailingController(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @GetMapping("/fails")
  String fail() {
    throw new IllegalStateException(MESSAGE);
  }

  @PostMapping("/fails")
  String failOnBody(@RequestBody String body) {
    throw new IllegalStateException(MESSAGE + body);
  }

  @GetMapping("/fails-with-an-error")
  String failWithAnError() {
    throw new NoClassDefFoundError(MESSAGE);
  }

  @GetMapping("/fails-in-writing")
  UnwritableAnswer failInWriting() {
    return new UnwritableAnswer("ana@example.com");
  }

  @GetMapping("/fails-in-a-query")
  Object failInAQuery() {
    return entityManager
        .createNativeQuery("select cast(:email as integer)")
        .setParameter("email", "ana@example.com")
        .getSingleResult();
  }
}
