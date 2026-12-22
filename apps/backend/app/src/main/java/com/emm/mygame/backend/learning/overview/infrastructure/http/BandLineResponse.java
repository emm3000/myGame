package com.emm.mygame.backend.learning.overview.infrastructure.http;

import com.emm.mygame.backend.learning.curriculum.domain.BandProgress;

record BandLineResponse(int band, int count, int total) {

  static BandLineResponse of(BandProgress progress) {
    return new BandLineResponse(progress.band().number(), progress.count(), progress.total());
  }
}
