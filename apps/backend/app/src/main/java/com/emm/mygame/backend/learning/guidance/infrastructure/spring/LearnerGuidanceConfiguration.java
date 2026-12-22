package com.emm.mygame.backend.learning.guidance.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.frames.domain.TextCatalog;
import com.emm.mygame.backend.learning.guidance.domain.LearnerGuidance;
import com.emm.mygame.backend.learning.reviews.domain.ReviewCalendar;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class LearnerGuidanceConfiguration {

  @Bean
  LearnerGuidance learnerGuidance(
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      TextCatalog textCatalog,
      ReviewCalendar reviewCalendar) {
    return new LearnerGuidance(lessonCatalog, bandCatalog, textCatalog, reviewCalendar);
  }
}
