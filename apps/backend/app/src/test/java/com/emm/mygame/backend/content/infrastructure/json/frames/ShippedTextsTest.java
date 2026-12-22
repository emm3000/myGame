package com.emm.mygame.backend.content.infrastructure.json.frames;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.SharedPostgres;
import com.emm.mygame.backend.learning.frames.domain.FrameToken;
import com.emm.mygame.backend.learning.frames.domain.TextCatalog;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ShippedTextsTest extends SharedPostgres {

  private final TextCatalog textCatalog;

  ShippedTextsTest(TextCatalog textCatalog) {
    this.textCatalog = textCatalog;
  }

  @Test
  void the_tokens_of_every_shipped_sentence_join_into_the_sentence() {
    assertThat(textCatalog.texts())
        .isNotEmpty()
        .allSatisfy(text ->
            assertThat(text.sentences())
                .isNotEmpty()
                .allSatisfy(
                    sentence -> assertThat(joined(text.id(), sentence)).isEqualTo(sentence)));
  }

  private String joined(String textId, String sentence) {
    return textCatalog.findTokensOrWholeSentence(textId, sentence).stream()
        .map(FrameToken::text)
        .collect(Collectors.joining());
  }
}
