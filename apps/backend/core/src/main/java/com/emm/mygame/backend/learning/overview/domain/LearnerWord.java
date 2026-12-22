package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;

public sealed interface LearnerWord permits KeptWord, UnreviewedWord, ShownWord {

  String wordId();

  WordStanding standing();

  WordSupport support();
}
