package com.emm.mygame.backend.learning.curriculum.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.List;

public interface BandStartRepository {

  List<BandStart> findStarts(PlayerId playerId);

  void addIfAbsent(PlayerId playerId, BandStart start);
}
