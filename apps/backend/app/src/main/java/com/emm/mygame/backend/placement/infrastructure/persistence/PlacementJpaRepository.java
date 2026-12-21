package com.emm.mygame.backend.placement.infrastructure.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

interface PlacementJpaRepository extends Repository<PlacementEntity, UUID> {

  Optional<PlacementEntity> findById(UUID playerId);

  @Transactional
  @Modifying
  @NativeQuery(
      """
      insert into placements (player_id, kind, decided_at)
      values (:playerId, cast(:kind as placement_kind), :decidedAt)
      on conflict (player_id) do nothing
      """)
  int addIfAbsent(UUID playerId, String kind, Instant decidedAt);
}
