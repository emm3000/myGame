package com.emm.mygame.backend.learning.frames.domain;

class InMemoryFrameCatalogTest extends FrameCatalogContractTest {

  @Override
  protected FrameCatalog recordedFrames() {
    InMemoryFrameCatalog frames = new InMemoryFrameCatalog();
    frames.addFrame(
        "word-61",
        new PlainText("We "),
        new LinkedText("leave", "word-61"),
        new PlainText(" after "),
        new LinkedText("dinner", "word-38"),
        new PlainText("."));
    frames.addFrame(
        "word-61",
        new PlainText("We ____ after "),
        new LinkedText("dinner", "word-38"),
        new PlainText("."));
    frames.addAnswerForms("word-61", "leave", "leaves", "left", "leaved", "leaving", "leavings");
    return frames;
  }
}
