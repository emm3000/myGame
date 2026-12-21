package com.emm.mygame.backend.account.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface PlayerJpaRepository extends JpaRepository<PlayerEntity, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select player.id from PlayerEntity player where player.id = :id")
  Optional<UUID> lock(UUID id);
}
