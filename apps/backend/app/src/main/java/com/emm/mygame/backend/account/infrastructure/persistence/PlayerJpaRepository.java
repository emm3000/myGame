package com.emm.mygame.backend.account.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

interface PlayerJpaRepository extends JpaRepository<PlayerEntity, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select player.id from PlayerEntity player where player.id = :id")
  Optional<UUID> lock(UUID id);

  @Query("select player.id from PlayerEntity player where lower(player.email) = lower(:email)")
  Optional<UUID> findIdByEmail(String email);

  @Query("select player from PlayerEntity player where lower(player.email) = lower(:email)")
  Optional<PlayerEntity> findByEmail(String email);

  @Transactional
  @Modifying
  @NativeQuery(
      """
      insert into players (id, email, password_hash, created_at, scaffold)
      values (:id, :email, :passwordHash, :createdAt, cast(:scaffold as scaffold))
      """)
  void add(UUID id, String email, String passwordHash, Instant createdAt, String scaffold);

  @Transactional
  @Modifying
  @NativeQuery("update players set password_hash = :passwordHash where id = :id")
  void storePasswordHash(UUID id, String passwordHash);

  @Transactional
  @NativeQuery(
      """
      update players
      set scaffold = cast(:scaffold as scaffold), scaffold_version = scaffold_version + 1
      where id = :id
      returning id, email, scaffold, scaffold_version, email_verified_at, password_hash
      """)
  Optional<PlayerEntity> storeScaffold(UUID id, String scaffold);
}
