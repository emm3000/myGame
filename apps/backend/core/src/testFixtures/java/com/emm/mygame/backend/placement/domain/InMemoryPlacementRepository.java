package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryPlacementRepository implements PlacementRepository {

  private final Map<PlayerId, Placement> placements = new HashMap<>();

  @Override
  public Optional<Placement> find(PlayerId playerId) {
    return Optional.ofNullable(placements.get(playerId));
  }

  @Override
  public void add(PlayerId playerId, Placement placement) {
    if (placements.putIfAbsent(playerId, asStored(placement)) != null) {
      throw new PlacementAlreadyStoredException();
    }
  }

  private static Placement asStored(Placement placement) {
    return switch (placement) {
      case SkippedPlacement skipped -> skipped;
      case TakenPlacement(
              Instant begunAt,
              List<PlacementSample> samples,
              List<PlacementScore> scores) ->
          new TakenPlacement(begunAt, inBandOrder(samples), scores);
    };
  }

  private static List<PlacementSample> inBandOrder(List<PlacementSample> samples) {
    return samples.stream().sorted(Comparator.comparing(PlacementSample::band)).toList();
  }
}
