package com.emm.mygame.backend.account.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface AccountTokenJpaRepository extends JpaRepository<AccountTokenEntity, String> {

  @Query("select token.playerId from AccountTokenEntity token where token.tokenDigest = :digest")
  Optional<UUID> findPlayerId(String digest);

  List<AccountTokenEntity> findByPlayerId(UUID playerId);
}
