package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.ChromeProgress;

public interface ChromeProgressReader {

  ChromeProgress findProgress(PlayerId playerId);
}
