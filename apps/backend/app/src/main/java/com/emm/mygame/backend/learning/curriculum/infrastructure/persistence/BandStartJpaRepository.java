package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface BandStartJpaRepository extends Repository<BandStartEntity, BandStartId> {

  List<BandStartEntity> findByIdPlayerIdOrderByIdBand(UUID playerId);
}
