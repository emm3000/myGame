package com.emm.mygame.backend.content.infrastructure.json.frames;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.content.infrastructure.json.LessonFolder;
import com.emm.mygame.backend.learning.frames.domain.LinkedText;
import com.emm.mygame.backend.learning.frames.domain.PlainText;
import com.emm.mygame.backend.learning.frames.domain.TextCatalog;
import com.emm.mygame.backend.learning.frames.domain.TextCatalogContractTest;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TextCatalogAdapterTest extends TextCatalogContractTest {

  private TextCatalog texts;

  @BeforeEach
  void readTheRecord(@TempDir Path path) throws IOException, URISyntaxException {
    texts = new TextCatalogAdapter(LessonFolder.ofTheRecord(path).read());
  }

  @Override
  protected TextCatalog recordedTexts() {
    return texts;
  }

  @Test
  void a_homograph_links_to_the_card_its_text_names() {
    assertThat(texts.findTokensOrWholeSentence("text-2", "My neighbor left after dinner."))
        .contains(new LinkedText("left", "word-61"));
  }

  @Test
  void a_word_its_text_names_in_no_card_sense_is_not_linked() {
    assertThat(texts.findTokensOrWholeSentence("text-2", "Her gift was a glass plate."))
        .containsExactly(
            new PlainText("Her "),
            new LinkedText("gift", "word-53"),
            new PlainText(" was a glass "),
            new LinkedText("plate", "word-60"),
            new PlainText("."));
  }
}
