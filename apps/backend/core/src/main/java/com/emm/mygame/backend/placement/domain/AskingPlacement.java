package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Band;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;

public record AskingPlacement(
    Band band, List<PlacementQuestion> questions, Scaffold scaffold, List<PlacementScore> scores)
    implements PlacementView {

  public AskingPlacement {
    questions = List.copyOf(questions);
    scores = List.copyOf(scores);
  }
}
