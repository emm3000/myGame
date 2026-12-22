package com.emm.mygame.backend.learning.frames.domain;

import java.util.List;

class InMemoryTextCatalogTest extends TextCatalogContractTest {

  @Override
  protected TextCatalog recordedTexts() {
    InMemoryTextCatalog texts = new InMemoryTextCatalog();
    texts.addText(new Text("text-1", "lesson-1", "Home", List.of("This is my home.")));
    texts.addText(
        new Text(
            "text-2",
            "lesson-3",
            "After Dinner",
            List.of(
                "My neighbor left after dinner.",
                "Her gift was a glass plate.",
                "It's in my kitchen.")));
    texts.linkSentence(
        "text-1",
        new PlainText("This is my "),
        new LinkedText("home", "lesson-1-1"),
        new PlainText("."));
    return texts;
  }
}
