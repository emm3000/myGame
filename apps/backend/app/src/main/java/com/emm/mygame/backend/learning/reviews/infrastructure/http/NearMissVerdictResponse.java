package com.emm.mygame.backend.learning.reviews.infrastructure.http;

record NearMissVerdictResponse(String kind) implements ReviewVerdictResponse {

  NearMissVerdictResponse() {
    this("nearMiss");
  }
}
