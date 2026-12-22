package com.emm.mygame.backend.account.infrastructure.persistence;

import jakarta.persistence.Tuple;
import java.util.UUID;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.Repository;

interface ChromeProgressJpaRepository extends Repository<PlayerEntity, UUID> {

  @NativeQuery(
      """
      select
        array(select word_id from cards where player_id = :playerId) as held_word_ids,
        array(select lesson_id from retained_lessons where player_id = :playerId)
          as retained_lesson_ids
      """)
  Tuple findProgress(UUID playerId);
}
