package com.emm.mygame.backend.account.application.readchromephase;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public record ReadChromePhaseCommand(PlayerId playerId, Scaffold scaffold) {}
