package com.emm.mygame.backend.placement.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PlacementWordJpaRepository extends JpaRepository<PlacementWordEntity, PlacementWordId> {

  List<PlacementWordEntity> findByIdPlayerIdOrderByIdBandAscIdPositionAsc(UUID playerId);
}
