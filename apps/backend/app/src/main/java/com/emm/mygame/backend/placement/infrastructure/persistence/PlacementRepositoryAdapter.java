package com.emm.mygame.backend.placement.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.placement.domain.Placement;
import com.emm.mygame.backend.placement.domain.PlacementAlreadyStoredException;
import com.emm.mygame.backend.placement.domain.PlacementRepository;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import com.emm.mygame.backend.placement.domain.PlacementScore;
import com.emm.mygame.backend.placement.domain.PlacementScoreAlreadyStoredException;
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
  private final PlacementScoreJpaRepository scores;

  PlacementRepositoryAdapter(
      PlacementJpaRepository placements,
      PlacementWordJpaRepository words,
      PlacementScoreJpaRepository scores) {
    this.placements = placements;
    this.words = words;
    this.scores = scores;
  }

  @Override
  public Optional<Placement> find(PlayerId playerId) {
    return placements
        .findById(playerId.value())
        .map(stored ->
            switch (stored.kind()) {
              case SKIPPED -> PlacementMapper.toSkipped(stored);
              case TAKEN -> PlacementMapper.toTaken(stored, wordsOf(playerId), scoresOf(playerId));
            });
  }

  @Override
  @Transactional
  public void add(PlayerId playerId, Placement placement) {
    switch (placement) {
      case SkippedPlacement(Instant skippedAt) ->
          insert(playerId, PlacementKind.SKIPPED, skippedAt);
      case TakenPlacement(
              Instant begunAt,
              List<PlacementSample> samples,
              List<PlacementScore> taken) -> {
        insert(playerId, PlacementKind.TAKEN, begunAt);
        words.saveAllAndFlush(
            samples.stream()
                .flatMap(sample -> PlacementWordMapper.toEntities(playerId, sample).stream())
                .toList());
        taken.forEach(score -> addScore(playerId, score));
      }
    }
  }

  @Override
  @Transactional
  public void addScore(PlayerId playerId, PlacementScore score) {
    int inserted =
        scores.addIfAbsent(
            playerId.value(),
            PlacementWordMapper.storedNumberOf(score.band()),
            score.score(),
            score.takenAt());
    if (inserted == 0) {
      throw new PlacementScoreAlreadyStoredException();
    }
  }

  private List<PlacementWordEntity> wordsOf(PlayerId playerId) {
    return words.findByIdPlayerIdOrderByIdBandAscIdPositionAsc(playerId.value());
  }

  private List<PlacementScoreEntity> scoresOf(PlayerId playerId) {
    return scores.findByIdPlayerIdOrderByIdBandAsc(playerId.value());
  }

  private void insert(PlayerId playerId, PlacementKind kind, Instant decidedAt) {
    int inserted =
        placements.addIfAbsent(playerId.value(), PlacementKindConverter.labelOf(kind), decidedAt);
    if (inserted == 0) {
      throw new PlacementAlreadyStoredException();
    }
  }
}
