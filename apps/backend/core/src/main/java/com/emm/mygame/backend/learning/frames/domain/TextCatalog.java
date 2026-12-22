package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;

public interface TextCatalog {

  List<Text> texts();

  List<FrameToken> findTokensOrWholeSentence(String textId, String sentence);
}
