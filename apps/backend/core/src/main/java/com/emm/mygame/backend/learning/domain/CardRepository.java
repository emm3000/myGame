package com.emm.mygame.backend.learning.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.List;

public interface CardRepository {

  List<HeldCard> findCards(PlayerId playerId);

  void saveAll(PlayerId playerId, List<HeldCard> cards);
}
