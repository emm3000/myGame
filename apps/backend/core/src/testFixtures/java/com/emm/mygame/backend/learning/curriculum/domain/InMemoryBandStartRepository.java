package com.emm.mygame.backend.learning.curriculum.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InMemoryBandStartRepository implements BandStartRepository {

  private final Map<PlayerId, Map<Band, BandStart>> starts = new HashMap<>();

  @Override
  public List<BandStart> findStarts(PlayerId playerId) {
    return List.copyOf(starts.getOrDefault(playerId, Map.of()).values());
  }

  @Override
  public void addIfAbsent(PlayerId playerId, BandStart start) {
    var stored = new BandStart(start.band(), start.startedAt().truncatedTo(ChronoUnit.MILLIS));
    starts
        .computeIfAbsent(playerId, _ -> new EnumMap<>(Band.class))
        .putIfAbsent(stored.band(), stored);
  }
}
