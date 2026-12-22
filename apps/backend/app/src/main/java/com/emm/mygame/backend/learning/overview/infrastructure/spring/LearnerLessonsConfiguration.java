package com.emm.mygame.backend.learning.overview.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.overview.domain.LearnerLessons;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class LearnerLessonsConfiguration {

  @Bean
  LearnerLessons learnerLessons(
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      FrameCatalog frameCatalog,
      KeptWordRule keptWordRule) {
    return new LearnerLessons(lessonCatalog, bandCatalog, frameCatalog, keptWordRule);
  }
}
