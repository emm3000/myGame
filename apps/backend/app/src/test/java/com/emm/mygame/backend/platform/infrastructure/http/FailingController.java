package com.emm.mygame.backend.platform.infrastructure.http;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@TestComponent
@RestController
class FailingController {

  @GetMapping("/fails")
  String fail() {
    throw new IllegalStateException("a handler failed");
  }
}
