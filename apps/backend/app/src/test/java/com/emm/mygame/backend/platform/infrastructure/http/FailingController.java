package com.emm.mygame.backend.platform.infrastructure.http;

import java.sql.SQLException;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@TestComponent
@RestController
class FailingController {

  static final String MESSAGE = "a handler failed for ana@example.com";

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

  @GetMapping("/fails-in-a-query")
  String failInAQuery() {
    throw new DataIntegrityViolationException(MESSAGE, new SQLException(MESSAGE, "23514"));
  }
}
