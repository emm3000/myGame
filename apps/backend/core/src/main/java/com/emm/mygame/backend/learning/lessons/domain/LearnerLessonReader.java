package com.emm.mygame.backend.learning.lessons.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.frames.domain.WordHelp;
import com.emm.mygame.backend.learning.memory.domain.EnteredCard;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.learning.overview.domain.StoredLearner;
import com.emm.mygame.backend.learning.retention.domain.WordRetention;
import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import com.emm.mygame.backend.learning.scaffold.domain.WordSupport;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

class LearnerLessonReader {

  private final Map<String, MemoryCard> cardsByWordId;
  private final Set<String> retainedLessonIds;
  private final Set<String> keptWordIds;
  private final WordRetention retention;
  private final WordHelp wordHelp;

  LearnerLessonReader(StoredLearner learner, Set<String> keptWordIds, WordHelp wordHelp) {
    this.cardsByWordId =
        learner.cards().stream()
            .collect(Collectors.toUnmodifiableMap(HeldCard::wordId, HeldCard::card));
    this.retainedLessonIds = Set.copyOf(learner.retainedLessonIds());
    this.keptWordIds = keptWordIds;
    this.retention = new WordRetention(learner.cards());
    this.wordHelp = wordHelp;
  }

  LearnerLesson readLesson(Lesson lesson) {
    return new LearnerLesson(
        lesson,
        lesson.isStudiedWith(cardsByWordId.keySet()),
        retainedLessonIds.contains(lesson.id()),
        lesson.words().stream().map(word -> readWord(word, lesson)).toList(),
        countEnteringWords(lesson));
  }

  private LearnerWord readWord(LessonWord word, Lesson lesson) {
    WordStanding standing = retention.findStanding(word.id());
    WordSupport support = wordHelp.chooseSupport(word, lesson);
    if (keptWordIds.contains(word.id())) {
      return new KeptWord(word.id(), standing, support);
    }
    String form = word.acceptedForms().getFirst();
    if (cardsByWordId.get(word.id()) instanceof EnteredCard) {
      return new UnreviewedWord(word.id(), form, standing, support, wordHelp.readAnchorFrame(word));
    }
    return new ShownWord(word.id(), form, standing, support);
  }

  private int countEnteringWords(Lesson lesson) {
    return (int)
        lesson.words().stream().filter(word -> !cardsByWordId.containsKey(word.id())).count();
  }
}
