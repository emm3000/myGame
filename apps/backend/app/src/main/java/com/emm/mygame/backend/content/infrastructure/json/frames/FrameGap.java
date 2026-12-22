package com.emm.mygame.backend.content.infrastructure.json.frames;

import com.emm.mygame.backend.content.infrastructure.json.LexiconFrame;

record FrameGap(int startsAt, int endsAt) {

  private static final String BLANK = "____";

  static FrameGap of(LexiconFrame frame) {
    String[] aroundBlanks = frame.gappedFrame().split(BLANK, -1);
    String opening = aroundBlanks[0];
    String closing = aroundBlanks[aroundBlanks.length - 1];
    return new FrameGap(opening.length(), frame.frame().length() - closing.length());
  }

  boolean holds(int index) {
    return startsAt <= index && index < endsAt;
  }
}
