package com.emm.mygame.backend.placement.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.PlacementAlreadyStoredException;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import com.emm.mygame.backend.placement.domain.SkippedPlacement;
import com.emm.mygame.backend.placement.domain.TakenPlacement;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class PlacementRepositoryAdapter implements PlacementRepository {

  private final PlacementJpaRepository placements;
  private final PlacementWordJpaRepository words;

  PlacementRepositoryAdapter(PlacementJpaRepository placements, PlacementWordJpaRepository words) {
    this.placements = placements;
    this.words = words;
  }

  @Override
  public Optional<Placement> find(PlayerId playerId) {
    return placements
        .findById(playerId.value())
        .map(stored ->
            switch (stored.kind()) {
              case SKIPPED -> PlacementMapper.toSkipped(stored);
              case TAKEN -> PlacementMapper.toTaken(stored, wordsOf(playerId));
            });
  }

  @Override
  @Transactional
  public void add(PlayerId playerId, Placement placement) {
    switch (placement) {
      case SkippedPlacement(Instant skippedAt) ->
          insert(playerId, PlacementKind.SKIPPED, skippedAt);
      case TakenPlacement(Instant begunAt, List<PlacementSample> samples, _) -> {
        insert(playerId, PlacementKind.TAKEN, begunAt);
        words.saveAllAndFlush(
            samples.stream()
                .flatMap(sample -> PlacementWordMapper.toEntities(playerId, sample).stream())
                .toList());
      }
    }
  }

  private List<PlacementWordEntity> wordsOf(PlayerId playerId) {
    return words.findByIdPlayerIdOrderByIdBandAscIdPositionAsc(playerId.value());
  }

  private void insert(PlayerId playerId, PlacementKind kind, Instant decidedAt) {
    int inserted =
        placements.addIfAbsent(playerId.value(), PlacementKindConverter.labelOf(kind), decidedAt);
    if (inserted == 0) {
      throw new PlacementAlreadyStoredException();
    }
  }
}
