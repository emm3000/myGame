package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.ChromeProgress;

public interface ChromeProgressReader {

  ChromeProgress progressOf(PlayerId playerId);
}
