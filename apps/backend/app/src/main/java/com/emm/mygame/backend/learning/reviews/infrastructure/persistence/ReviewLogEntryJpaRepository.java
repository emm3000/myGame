package com.emm.mygame.backend.learning.reviews.infrastructure.persistence;

import org.springframework.data.repository.Repository;

interface ReviewLogEntryJpaRepository extends Repository<ReviewLogEntryEntity, Long> {

  void save(ReviewLogEntryEntity entry);
}
