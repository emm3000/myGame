package com.emm.mygame.backend.placement.infrastructure.http;

import com.emm.mygame.backend.placement.domain.PlacementScore;
import com.emm.mygame.backend.platform.infrastructure.http.WireInstant;

record PlacementScoreResponse(int band, int score, String takenAt, boolean isPlacedOut) {

  static PlacementScoreResponse of(PlacementScore score) {
    return new PlacementScoreResponse(
        score.band().number(),
        score.score(),
        WireInstant.toText(score.takenAt()),
        score.isPlacedOut());
  }
}
