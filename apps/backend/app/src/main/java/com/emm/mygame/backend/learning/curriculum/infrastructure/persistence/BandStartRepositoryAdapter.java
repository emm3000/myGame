package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.BandStart;
import com.emm.mygame.backend.learning.curriculum.domain.BandStartRepository;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
class BandStartRepositoryAdapter implements BandStartRepository {

  private final BandStartJpaRepository starts;

  BandStartRepositoryAdapter(BandStartJpaRepository starts) {
    this.starts = starts;
  }

  @Override
  public List<BandStart> startsOf(PlayerId playerId) {
    return starts.findByIdPlayerIdOrderByIdBand(playerId.value()).stream()
        .map(BandStartMapper::toDomain)
        .toList();
  }
}
