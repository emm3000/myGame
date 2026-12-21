package com.emm.mygame.backend.account.infrastructure.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

interface SessionJpaRepository extends JpaRepository<SessionEntity, String> {

  @Transactional
  @Modifying(flushAutomatically = true)
  @Query(
      """
      insert into SessionEntity (tokenDigest, playerId, expiresAt)
      values (:tokenDigest, :playerId, :expiresAt)
      """)
  void open(String tokenDigest, UUID playerId, Instant expiresAt);

  @Transactional
  @NativeQuery(
      """
      update sessions set expires_at = :expiresAt
      where token_digest = :tokenDigest and expires_at > :now
      returning player_id
      """)
  Optional<UUID> renew(String tokenDigest, Instant now, Instant expiresAt);

  @Transactional
  @Modifying
  @Query("delete from SessionEntity where tokenDigest = :tokenDigest")
  void close(String tokenDigest);

  @Transactional
  @Modifying
  @Query("delete from SessionEntity where playerId = :playerId")
  void closeSessionsOf(UUID playerId);
}
