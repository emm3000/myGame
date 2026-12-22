package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.curriculum.domain.LaterFrame;
import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonTopic;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.curriculum.domain.WordFrame;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

class LessonCatalogAdapter implements LessonCatalog {

  private final List<Lesson> lessons;
  private final Map<String, Lesson> lessonsById;
  private final Map<String, Lesson> lessonsByWordId;
  private final HeadwordList headwords;

  LessonCatalogAdapter(LessonFiles files) {
    this.lessons = lessonsOf(files);
    this.lessonsById =
        lessons.stream()
            .collect(
                Collectors.toUnmodifiableMap(Lesson::id, Function.identity(), (first, _) -> first));
    this.lessonsByWordId =
        lessons.stream()
            .flatMap(lesson -> lesson.words().stream().map(word -> Map.entry(word.id(), lesson)))
            .collect(
                Collectors.toUnmodifiableMap(
                    Map.Entry::getKey, Map.Entry::getValue, (first, _) -> first));
    this.headwords = files.headwords();
  }

  @Override
  public List<Lesson> lessons() {
    return lessons;
  }

  @Override
  public Optional<Lesson> findLesson(String lessonId) {
    return Optional.ofNullable(lessonsById.get(lessonId));
  }

  @Override
  public Optional<Lesson> findLessonOfWord(String wordId) {
    return Optional.ofNullable(lessonsByWordId.get(wordId));
  }

  @Override
  public boolean isHeadword(String word) {
    return headwords.findBand(word).isPresent();
  }

  private static List<Lesson> lessonsOf(LessonFiles files) {
    List<Lesson> lessons = new ArrayList<>();
    LessonTopic topic = LessonTopic.DAY_TO_DAY;
    for (LessonOfFiles lesson : files.lessons()) {
      if (lesson.teachesOnlyWorkWords()) {
        topic = LessonTopic.WORK;
      }
      List<LessonWord> words =
          lesson.words().stream().map(LessonCatalogAdapter::lessonWordOf).toList();
      lessons.add(new Lesson(lesson.id(), lesson.theme(), topic, words));
    }
    return List.copyOf(lessons);
  }

  private static LessonWord lessonWordOf(LexiconEntry entry) {
    return new LessonWord(
        entry.id(),
        Stream.concat(Stream.of(entry.lemma()), entry.acceptedForms().stream()).toList(),
        entry.gloss().es(),
        entry.definition(),
        wordFrameOf(entry.frames().getFirst()),
        entry.frames().stream()
            .skip(1)
            .map(later -> new LaterFrame(later.fromLessonId(), wordFrameOf(later)))
            .toList());
  }

  private static WordFrame wordFrameOf(LexiconFrame frame) {
    return new WordFrame(frame.frame(), frame.gappedFrame());
  }
}
