package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;

public record LessonFiles(
    CurriculumFile curriculum,
    List<LessonOfFiles> lessons,
    List<LexiconEntry> lexicon,
    GrammarFile grammar,
    HeadwordList headwords,
    TeachingList teachingList,
    TextsFile texts) {

  public LessonFiles {
    lessons = List.copyOf(lessons);
    lexicon = List.copyOf(lexicon);
  }

  List<LessonOfFiles> chromeLessons() {
    return lessons.stream().limit(curriculum.chromeLessonCount()).toList();
  }

  List<LessonOfFiles> laterLessons() {
    return lessons.stream().skip(curriculum.chromeLessonCount()).toList();
  }

  HeadwordList bandHeadwords() {
    return headwords.without(grammar.frameWords());
  }
}
