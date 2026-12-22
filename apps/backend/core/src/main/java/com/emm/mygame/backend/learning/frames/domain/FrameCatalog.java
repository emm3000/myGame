package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;
import java.util.Set;

public interface FrameCatalog {

  List<FrameToken> tokensOrWholeFrameOf(String wordId, String frame);

  Set<String> answerFormsOf(String wordId);
}
