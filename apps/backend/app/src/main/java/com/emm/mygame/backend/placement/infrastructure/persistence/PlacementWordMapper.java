package com.emm.mygame.backend.placement.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.placement.domain.PlacementSample;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

final class PlacementWordMapper {

  private PlacementWordMapper() {}

  static List<PlacementWordEntity> toEntities(PlayerId playerId, PlacementSample sample) {
    int storedBand = storedNumberOf(sample.band());
    List<String> wordIds = sample.wordIds();
    return IntStream.range(0, wordIds.size())
        .mapToObj(index ->
            new PlacementWordEntity(
                new PlacementWordId(playerId.value(), storedBand, index + 1), wordIds.get(index)))
        .toList();
  }

  static List<PlacementSample> toDomain(List<PlacementWordEntity> wordsInOrder) {
    Map<Band, List<String>> wordIdsByBand =
        wordsInOrder.stream()
            .collect(
                Collectors.groupingBy(
                    word -> bandOf(word.getId().band()),
                    LinkedHashMap::new,
                    Collectors.mapping(PlacementWordEntity::wordId, Collectors.toList())));
    return wordIdsByBand.entrySet().stream()
        .map(drawn -> new PlacementSample(drawn.getKey(), drawn.getValue()))
        .toList();
  }

  private static int storedNumberOf(Band band) {
    return switch (band) {
      case ONE -> 1;
      case TWO -> 2;
      case THREE -> 3;
    };
  }

  private static Band bandOf(int storedNumber) {
    return switch (storedNumber) {
      case 1 -> Band.ONE;
      case 2 -> Band.TWO;
      case 3 -> Band.THREE;
      default -> throw new IllegalStateException("Stored band " + storedNumber + " is unknown");
    };
  }
}
