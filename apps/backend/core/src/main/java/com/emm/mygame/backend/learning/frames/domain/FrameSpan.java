package com.emm.mygame.backend.learning.frames.domain;

public sealed interface FrameSpan permits PlainSpan, SupportedSpan, UnsupportedSpan {

  String text();

  boolean isOfWord(String wordId);
}
