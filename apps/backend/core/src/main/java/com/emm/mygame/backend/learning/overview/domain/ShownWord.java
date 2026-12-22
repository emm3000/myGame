package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;

public record ShownWord(String wordId, String word, WordStanding standing, WordSupport support)
    implements LearnerWord {}
