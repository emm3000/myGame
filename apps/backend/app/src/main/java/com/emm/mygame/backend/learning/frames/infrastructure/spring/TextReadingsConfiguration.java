package com.emm.mygame.backend.learning.frames.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.frames.domain.TextCatalog;
import com.emm.mygame.backend.learning.frames.domain.TextReadings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class TextReadingsConfiguration {

  @Bean
  TextReadings textReadings(
      LessonCatalog lessonCatalog, BandCatalog bandCatalog, TextCatalog textCatalog) {
    return new TextReadings(lessonCatalog, bandCatalog, textCatalog);
  }
}
