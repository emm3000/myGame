package com.emm.mygame.backend.content.infrastructure.json.frames;

import com.emm.mygame.backend.content.infrastructure.json.LessonFiles;
import com.emm.mygame.backend.content.infrastructure.json.LessonOfFiles;
import com.emm.mygame.backend.content.infrastructure.json.LexiconEntry;
import com.emm.mygame.backend.content.infrastructure.json.LexiconFrame;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameToken;
import com.emm.mygame.backend.learning.frames.domain.PlainText;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

class FrameCatalogAdapter implements FrameCatalog {

  private final Map<String, Map<String, List<FrameToken>>> tokensByWordId = new HashMap<>();

  FrameCatalogAdapter(LessonFiles files) {
    CardWords cardWords = new CardWords(files);
    for (LessonOfFiles lesson : files.lessons()) {
      for (LexiconEntry word : lesson.words()) {
        tokensByWordId.put(word.id(), tokensByFrameOf(word, cardWords));
      }
    }
  }

  @Override
  public List<FrameToken> tokensOrWholeFrameOf(String wordId, String frame) {
    return tokensByWordId
        .getOrDefault(wordId, Map.of())
        .getOrDefault(frame, List.of(new PlainText(frame)));
  }

  private static Map<String, List<FrameToken>> tokensByFrameOf(
      LexiconEntry word, CardWords cardWords) {
    Map<String, List<FrameToken>> tokensByFrame = new HashMap<>();
    for (LexiconFrame frame : word.frames()) {
      FrameGap gap = FrameGap.of(frame);
      WordLinker byForm =
          (form, _) -> cardWords.wordIdOf(form, word.homographs(), frame.noCardSense());
      WordLinker byPlaceThenForm =
          (form, startsAt) ->
              gap.holds(startsAt) ? Optional.of(word.id()) : byForm.wordIdOf(form, startsAt);
      tokensByFrame.put(frame.frame(), FrameScanner.tokensOf(frame.frame(), byPlaceThenForm));
      tokensByFrame.put(frame.gappedFrame(), FrameScanner.tokensOf(frame.gappedFrame(), byForm));
    }
    return Map.copyOf(tokensByFrame);
  }
}
