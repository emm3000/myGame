package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;

@FunctionalInterface
public interface Withholding {

  boolean withholds(String wordId, WordSupport support);
}
