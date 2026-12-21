package com.emm.mygame.backend.placement.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;

interface PlacementScoreJpaRepository extends Repository<PlacementScoreEntity, PlacementScoreId> {

  List<PlacementScoreEntity> findByIdPlayerIdOrderByIdBandAsc(UUID playerId);

  @Modifying
  @NativeQuery(
      """
      insert into placement_scores (player_id, band, score, taken_at)
      values (:playerId, :band, :score, :takenAt)
      on conflict (player_id, band) do nothing
      """)
  int addIfAbsent(UUID playerId, int band, int score, Instant takenAt);
}
