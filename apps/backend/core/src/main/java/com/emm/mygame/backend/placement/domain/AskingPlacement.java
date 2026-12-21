package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;

public record AskingPlacement(Band band, List<PlacementQuestion> questions, Scaffold scaffold)
    implements PlacementView {

  public AskingPlacement {
    questions = List.copyOf(questions);
  }
}
