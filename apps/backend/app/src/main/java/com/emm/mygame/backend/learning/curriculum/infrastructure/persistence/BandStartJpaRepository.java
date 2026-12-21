package com.emm.mygame.backend.learning.curriculum.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;

interface BandStartJpaRepository extends Repository<BandStartEntity, BandStartId> {

  List<BandStartEntity> findByIdPlayerIdOrderByIdBand(UUID playerId);

  @Modifying
  @NativeQuery(
      """
      insert into band_starts (player_id, band, started_at)
      values (:playerId, :band, :startedAt)
      on conflict (player_id, band) do nothing
      """)
  void addIfAbsent(UUID playerId, int band, Instant startedAt);
}
