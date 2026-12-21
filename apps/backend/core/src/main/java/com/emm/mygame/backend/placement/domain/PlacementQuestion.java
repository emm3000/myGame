package com.emm.mygame.backend.placement.domain;

import java.util.List;

public record PlacementQuestion(PlacementWord word, List<PlacementChoice> choices) {

  public PlacementQuestion {
    choices = List.copyOf(choices);
  }
}
