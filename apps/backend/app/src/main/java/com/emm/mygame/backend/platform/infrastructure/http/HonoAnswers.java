package com.emm.mygame.backend.platform.infrastructure.http;

import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

final class HonoAnswers {

  private static final MediaType PLAIN_TEXT =
      new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);

  private HonoAnswers() {}

  static ResponseEntity<String> notFound() {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .contentType(PLAIN_TEXT)
        .body("404 Not Found");
  }

  static ResponseEntity<String> malformedRequest() {
    return ResponseEntity.badRequest().build();
  }

  static ResponseEntity<String> serverFailure() {
    return ResponseEntity.internalServerError().build();
  }
}
