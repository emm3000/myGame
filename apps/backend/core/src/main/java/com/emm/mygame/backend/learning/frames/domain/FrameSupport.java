package com.emm.mygame.backend.learning.frames.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupportRule;
import java.util.List;
import java.util.Optional;

public class FrameSupport {

  private final LessonCatalog lessons;
  private final WordSupportRule supportRule;

  public FrameSupport(LessonCatalog lessons, WordSupportRule supportRule) {
    this.lessons = lessons;
    this.supportRule = supportRule;
  }

  public List<FrameSpan> buildSpans(List<FrameToken> tokens, Withholding withholding) {
    return tokens.stream().map(token -> spanOf(token, withholding)).toList();
  }

  private FrameSpan spanOf(FrameToken token, Withholding withholding) {
    return switch (token) {
      case PlainText(String text) -> new PlainSpan(text);
      case LinkedText(String text, String wordId) ->
          supportOf(wordId)
              .filter(support -> !withholding.withholds(wordId, support))
              .<FrameSpan>map(support -> new SupportedSpan(text, wordId, support))
              .orElseGet(() -> new UnsupportedSpan(text, wordId));
    };
  }

  private Optional<WordSupport> supportOf(String wordId) {
    return lessons.findLessonOfWord(wordId).flatMap(lesson -> supportIn(lesson, wordId));
  }

  private Optional<WordSupport> supportIn(Lesson lesson, String wordId) {
    return lesson.words().stream()
        .filter(word -> word.id().equals(wordId))
        .findFirst()
        .map(word -> supportRule.chooseSupport(word, lesson));
  }
}
