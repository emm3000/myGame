package com.emm.mygame.backend.learning.curriculum.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.BandProgressCounter;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class BandProgressConfiguration {

  @Bean
  BandProgressCounter bandProgressCounter(LessonCatalog lessonCatalog, BandCatalog bandCatalog) {
    return new BandProgressCounter(lessonCatalog, bandCatalog);
  }
}
