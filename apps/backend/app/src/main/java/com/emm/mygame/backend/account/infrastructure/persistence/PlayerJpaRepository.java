package com.emm.mygame.backend.account.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PlayerJpaRepository extends JpaRepository<PlayerEntity, UUID> {}
