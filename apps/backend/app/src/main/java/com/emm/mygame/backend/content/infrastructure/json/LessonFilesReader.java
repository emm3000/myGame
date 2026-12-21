package com.emm.mygame.backend.content.infrastructure.json;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.core.io.Resource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class LessonFilesReader {

  private final Resource folder;
  private final JsonMapper json;

  LessonFilesReader(Resource folder, JsonMapper json) {
    this.folder = folder;
    this.json = json;
  }

  LessonFiles read() throws IOException {
    CurriculumFile curriculum =
        parsed(folder.createRelative("curriculum.json"), CurriculumFile.class);
    List<LessonFile> lessons = new ArrayList<>();
    for (String lessonId : curriculum.lessonIds()) {
      lessons.add(lessonNamed(lessonId));
    }
    return new LessonFiles(curriculum, lessons);
  }

  private LessonFile lessonNamed(String lessonId) throws IOException {
    Resource file = folder.createRelative(lessonId + ".json");
    LessonFile lesson = parsed(file, LessonFile.class);
    if (!lessonId.equals(lesson.id())) {
      throw new IllegalStateException(
          "%s names %s, not %s".formatted(file.getDescription(), lesson.id(), lessonId));
    }
    return lesson;
  }

  private <T> T parsed(Resource file, Class<T> type) throws IOException {
    try {
      return json.readValue(file.getContentAsByteArray(), type);
    } catch (JacksonException malformed) {
      throw new IllegalStateException(file.getDescription() + " is malformed", malformed);
    }
  }
}
