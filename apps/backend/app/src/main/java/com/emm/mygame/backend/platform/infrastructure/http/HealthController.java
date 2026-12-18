package com.emm.mygame.backend.platform.infrastructure.http;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HealthController {

  private static final HealthResponse UP = new HealthResponse("ok");

  @GetMapping("/health")
  HealthResponse health() {
    return UP;
  }
}
