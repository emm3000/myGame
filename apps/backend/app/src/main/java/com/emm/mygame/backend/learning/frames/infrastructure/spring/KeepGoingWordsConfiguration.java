package com.emm.mygame.backend.learning.frames.infrastructure.spring;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.KeepGoingTerms;
import com.emm.mygame.backend.learning.frames.domain.KeepGoingWords;
import com.emm.mygame.backend.learning.memory.domain.CardSchedule;
import com.emm.mygame.backend.learning.memory.domain.MemoryTerms;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class KeepGoingWordsConfiguration {

  @Bean
  KeepGoingWords keepGoingWords(
      LessonCatalog lessonCatalog,
      BandCatalog bandCatalog,
      FrameCatalog frameCatalog,
      KeepGoingTerms keepGoingTerms) {
    return new KeepGoingWords(
        lessonCatalog,
        bandCatalog,
        frameCatalog,
        new CardSchedule(MemoryTerms.DEFAULT),
        keepGoingTerms);
  }
}
