package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.guidance.domain.CaughtUp;

record CaughtUpStepResponse(String kind, String reason, TextTitleResponse text)
    implements NextStepResponse {

  static CaughtUpStepResponse of(CaughtUp caughtUp) {
    return new CaughtUpStepResponse(
        "caughtUp", "lessonsDone", caughtUp.newestText().map(TextTitleResponse::of).orElse(null));
  }
}
