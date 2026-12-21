package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;

public interface FrameCatalog {

  List<FrameToken> tokensOrWholeFrameOf(String wordId, String frame);
}
