package com.emm.mygame.backend.learning.words.infrastructure.http;

import com.emm.mygame.backend.learning.words.domain.KeptCounts;

record KeptCountsResponse(int recall, int hold, int retained) {

  static KeptCountsResponse from(KeptCounts counts) {
    return new KeptCountsResponse(counts.recall(), counts.hold(), counts.retained());
  }
}
