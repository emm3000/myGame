package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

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

  @Override
  public void addScore(PlayerId playerId, PlacementScore score) {
    if (!(placements.get(playerId) instanceof TakenPlacement taken)) {
      throw new IllegalStateException("The player has no taken placement");
    }
    if (taken.scores().stream().anyMatch(stored -> stored.band() == score.band())) {
      throw new PlacementScoreAlreadyStoredException();
    }
    List<PlacementScore> scores = Stream.concat(taken.scores().stream(), Stream.of(score)).toList();
    placements.put(
        playerId, asStored(new TakenPlacement(taken.begunAt(), taken.samples(), scores)));
  }

  private static Placement asStored(Placement placement) {
    return switch (placement) {
      case SkippedPlacement skipped -> skipped;
      case TakenPlacement(
              Instant begunAt,
              List<PlacementSample> samples,
              List<PlacementScore> scores) ->
          new TakenPlacement(begunAt, drawnInBandOrder(samples), scoresInBandOrder(scores));
    };
  }

  private static List<PlacementScore> scoresInBandOrder(List<PlacementScore> scores) {
    return scores.stream().sorted(Comparator.comparing(PlacementScore::band)).toList();
  }

  private static List<PlacementSample> drawnInBandOrder(List<PlacementSample> samples) {
    return samples.stream()
        .filter(sample -> !sample.wordIds().isEmpty())
        .sorted(Comparator.comparing(PlacementSample::band))
        .toList();
  }
}
