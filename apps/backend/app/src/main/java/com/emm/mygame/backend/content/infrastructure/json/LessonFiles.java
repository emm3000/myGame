package com.emm.mygame.backend.content.infrastructure.json;

import java.util.List;

record LessonFiles(CurriculumFile curriculum, List<LessonFile> lessons) {

  LessonFiles {
    lessons = List.copyOf(lessons);
  }

  List<LessonFile> chromeLessons() {
    return lessons.stream().limit(curriculum.chromeLessonCount()).toList();
  }
}
