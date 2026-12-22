package com.emm.mygame.backend.learning.frames.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.LessonReadings;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class LessonReadingsConfiguration {

  @Bean
  LessonReadings lessonReadings(
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      FrameCatalog frameCatalog,
      KeptWordRule keptWordRule) {
    return new LessonReadings(lessonCatalog, bandCatalog, frameCatalog, keptWordRule);
  }
}
