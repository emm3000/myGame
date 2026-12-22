package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;

public interface TextCatalog {

  List<Text> texts();

  List<FrameToken> tokensOrWholeSentenceOf(String textId, String sentence);
}
