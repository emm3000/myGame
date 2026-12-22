package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import com.emm.mygame.backend.learning.prompts.domain.OfferedMeaning;

record OfferedMeaningResponse(String choiceId, String gloss) {

  static OfferedMeaningResponse from(OfferedMeaning offered) {
    return new OfferedMeaningResponse(offered.choiceId(), offered.meaning());
  }
}
