package com.emm.mygame.backend.learning.overview.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.frames.domain.ReadingFrames;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.retention.domain.WordRetention;
import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupportRule;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

class LearnerWords {

  private final Map<String, MemoryCard> cardsByWordId;
  private final Set<String> keptWordIds;
  private final WordRetention retention;
  private final WordSupportRule supportRule;
  private final ReadingFrames readingFrames;

  LearnerWords(
      List<HeldCard> cards,
      Set<String> keptWordIds,
      WordSupportRule supportRule,
      ReadingFrames readingFrames) {
    this.cardsByWordId =
        cards.stream().collect(Collectors.toUnmodifiableMap(HeldCard::wordId, HeldCard::card));
    this.keptWordIds = keptWordIds;
    this.retention = new WordRetention(cards);
    this.supportRule = supportRule;
    this.readingFrames = readingFrames;
  }

  boolean isStudied(Lesson lesson) {
    return lesson.isStudiedWith(cardsByWordId.keySet());
  }

  int enteringWordCountOf(Lesson lesson) {
    return (int)
        lesson.words().stream().filter(word -> !cardsByWordId.containsKey(word.id())).count();
  }

  LearnerWord learnerWordOf(LessonWord word, Lesson lesson) {
    WordStanding standing = retention.standingOf(word.id());
    WordSupport support = supportRule.supportOf(word, lesson);
    if (keptWordIds.contains(word.id())) {
      return new KeptWord(word.id(), standing, support);
    }
    String form = word.acceptedForms().getFirst();
    if (cardsByWordId.get(word.id()) instanceof EnteredCard) {
      return new UnreviewedWord(
          word.id(), form, standing, support, readingFrames.readingFrameOf(word));
    }
    return new ShownWord(word.id(), form, standing, support);
  }
}
