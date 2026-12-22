package com.emm.mygame.backend.content.infrastructure.json.frames;

import com.emm.mygame.backend.content.infrastructure.json.LessonFiles;
import com.emm.mygame.backend.content.infrastructure.json.TextsFile;
import com.emm.mygame.backend.learning.frames.domain.FrameToken;
import com.emm.mygame.backend.learning.frames.domain.PlainText;
import com.emm.mygame.backend.learning.frames.domain.Text;
import com.emm.mygame.backend.learning.frames.domain.TextCatalog;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class TextCatalogAdapter implements TextCatalog {

  private final List<Text> texts;
  private final Map<String, Map<String, List<FrameToken>>> tokensByTextId = new HashMap<>();

  TextCatalogAdapter(LessonFiles files) {
    this.texts = files.texts().entries().stream().map(TextCatalogAdapter::textOf).toList();
    CardWords cardWords = new CardWords(files);
    for (TextsFile.Entry entry : files.texts().entries()) {
      tokensByTextId.put(entry.id(), tokensBySentenceOf(entry, cardWords));
    }
  }

  @Override
  public List<Text> texts() {
    return texts;
  }

  @Override
  public List<FrameToken> findTokensOrWholeSentence(String textId, String sentence) {
    return tokensByTextId
        .getOrDefault(textId, Map.of())
        .getOrDefault(sentence, List.of(new PlainText(sentence)));
  }

  private static Text textOf(TextsFile.Entry entry) {
    return new Text(entry.id(), entry.fromLessonId(), entry.title(), entry.sentences());
  }

  private static Map<String, List<FrameToken>> tokensBySentenceOf(
      TextsFile.Entry entry, CardWords cardWords) {
    WordLinker byForm =
        (form, _) -> cardWords.findWordId(form, entry.homographs(), entry.noCardSense());
    Map<String, List<FrameToken>> tokensBySentence = new HashMap<>();
    for (String sentence : entry.sentences()) {
      tokensBySentence.put(sentence, FrameScanner.scan(sentence, byForm));
    }
    return Map.copyOf(tokensBySentence);
  }
}
