package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public record PlacementWord(
    String id, String headword, String word, String gloss, String definition, boolean isChrome) {

  public String meaningUnder(Scaffold scaffold) {
    return switch (scaffold) {
      case ES -> gloss;
      case NONE -> definition;
    };
  }
}
