package com.emm.mygame.backend.learning.frames.domain;

public sealed interface FrameToken permits LinkedText, PlainText {

  String text();
}
