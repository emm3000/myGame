package com.emm.mygame.backend.learning.scaffold.infrastructure.json;

import com.emm.mygame.backend.learning.scaffold.domain.ChromeLesson;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import java.io.IOException;
import java.util.List;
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
@ImportRuntimeHints(ChromeLessonsConfiguration.ShippedFileHints.class)
@RegisterReflectionForBinding(ChromeLesson.class)
class ChromeLessonsConfiguration {

  static class ShippedFileHints implements RuntimeHintsRegistrar {

    @Override
    public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
      hints.resources().registerPattern("shipped-chrome-lessons.json");
    }
  }

  @Bean
  ChromeLessons chromeLessons(@Value("${mygame.chrome-lessons}") Resource file, JsonMapper json)
      throws IOException {
    List<ChromeLesson> lessons =
        json.readerForListOf(ChromeLesson.class).readValue(file.getContentAsByteArray());
    return new ChromeLessons(lessons);
  }
}
