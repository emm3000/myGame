package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;
import java.util.Set;

public interface FrameCatalog {

  List<FrameToken> findTokensOrWholeFrame(String wordId, String frame);

  Set<String> findAnswerForms(String wordId);
}
