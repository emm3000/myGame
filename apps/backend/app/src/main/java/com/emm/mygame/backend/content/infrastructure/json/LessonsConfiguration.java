package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.curriculum.domain.BandCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.frames.domain.TextCatalog;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLesson;
import com.emm.mygame.backend.learning.scaffold.domain.ChromeLessons;
import com.emm.mygame.backend.placement.domain.PlacementWordCatalog;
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
@RegisterReflectionForBinding({
  CurriculumFile.class,
  CurriculumFile.KeepGoing.class,
  CurriculumFile.WordsToWorkOn.class,
  CurriculumFile.FeedbackBudget.class,
  LessonFile.class,
  LexiconEntry.class,
  LexiconEntry.PartOfSpeech.class,
  LexiconEntry.Source.class,
  LexiconEntry.Gloss.class,
  LexiconEntry.OffListMark.class,
  LexiconFrame.class,
  GrammarFile.class,
  GrammarFile.Structure.class,
  GrammarFile.CefrjLevel.class,
  GrammarFile.IrregularVerb.class,
  TextsFile.class,
  TextsFile.Entry.class
})
class LessonsConfiguration {

  static class ShippedFilesHints implements RuntimeHintsRegistrar {

    @Override
    public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
      hints
          .resources()
          .registerPattern("lessons/*.json")
          .registerPattern("lessons/ngsl-1.2.csv")
          .registerPattern("lessons/ngsl-1.2-lemmatized-for-teaching.csv");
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
        files.chromeLessons().stream().map(LessonsConfiguration::chromeLessonOf).toList());
  }

  @Bean
  BandCatalog bandCatalog(LessonFiles files) {
    return new BandCatalogAdapter(files);
  }

  @Bean
  LessonCatalog lessonCatalog(LessonFiles files) {
    return new LessonCatalogAdapter(files);
  }

  @Bean
  FrameCatalog frameCatalog(LessonFiles files) {
    return new FrameCatalogAdapter(files);
  }

  @Bean
  TextCatalog textCatalog(LessonFiles files) {
    return new TextCatalogAdapter(files);
  }

  @Bean
  PlacementWordCatalog placementWordCatalog(LessonFiles files) {
    return new PlacementWordCatalogAdapter(files);
  }

  private static ChromeLesson chromeLessonOf(LessonOfFiles lesson) {
    return new ChromeLesson(lesson.id(), lesson.words().stream().map(LexiconEntry::id).toList());
  }
}
