package com.emm.mygame.backend.content.infrastructure.json.frames;

import com.emm.mygame.backend.content.infrastructure.json.LessonFiles;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.TextCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class FramesConfiguration {

  @Bean
  FrameCatalog frameCatalog(LessonFiles files) {
    return new FrameCatalogAdapter(files);
  }

  @Bean
  TextCatalog textCatalog(LessonFiles files) {
    return new TextCatalogAdapter(files);
  }
}
