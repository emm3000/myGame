package com.emm.mygame.backend.account.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface AccountTokenJpaRepository extends JpaRepository<AccountTokenEntity, String> {}
