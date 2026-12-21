package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.scaffold.domain.ChromeLesson;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import java.io.IOException;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import org.springframework.core.io.Resource;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@ImportRuntimeHints(LessonsConfiguration.ShippedFilesHints.class)
@RegisterReflectionForBinding({CurriculumFile.class, LessonFile.class})
class LessonsConfiguration {

  static class ShippedFilesHints implements RuntimeHintsRegistrar {

    @Override
    public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
      hints.resources().registerPattern("lessons/*.json");
    }
  }

  @Bean
  LessonFiles lessonFiles(@Value("${mygame.lessons}") Resource folder, JsonMapper json)
      throws IOException {
    return new LessonFilesReader(folder, json).read();
  }

  @Bean
  ChromeLessons chromeLessons(LessonFiles files) {
    return new ChromeLessons(
        files.chromeLessons().stream()
            .map(lesson -> new ChromeLesson(lesson.id(), lesson.wordIds()))
            .toList());
  }
}
