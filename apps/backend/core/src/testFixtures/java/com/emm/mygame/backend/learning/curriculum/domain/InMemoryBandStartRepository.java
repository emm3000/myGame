package com.emm.mygame.backend.learning.curriculum.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InMemoryBandStartRepository implements BandStartRepository {

  private final Map<PlayerId, List<BandStart>> starts = new HashMap<>();

  public void store(PlayerId playerId, BandStart start) {
    starts.computeIfAbsent(playerId, _ -> new ArrayList<>()).add(start);
  }

  @Override
  public List<BandStart> startsOf(PlayerId playerId) {
    return starts.getOrDefault(playerId, List.of()).stream()
        .sorted(Comparator.comparing(BandStart::band))
        .toList();
  }
}
