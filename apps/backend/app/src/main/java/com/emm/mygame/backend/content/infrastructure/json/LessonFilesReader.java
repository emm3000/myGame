package com.emm.mygame.backend.content.infrastructure.json;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.core.io.Resource;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.ObjectReader;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;

class LessonFilesReader {

  private final Resource folder;
  private final JsonMapper json;

  LessonFilesReader(Resource folder, JsonMapper json) {
    this.folder = folder;
    this.json = json;
  }

  LessonFiles read() throws IOException {
    CurriculumFile curriculum =
        parsed(file("curriculum.json"), json.readerFor(CurriculumFile.class));
    List<LexiconEntry> lexicon =
        parsed(file("words.json"), json.readerForListOf(LexiconEntry.class));
    Map<String, LexiconEntry> entries =
        lexicon.stream()
            .collect(Collectors.toMap(LexiconEntry::id, Function.identity(), (first, _) -> first));
    List<LessonOfFiles> lessons = new ArrayList<>();
    for (String lessonId : curriculum.lessonIds()) {
      lessons.add(lessonNamed(lessonId, entries));
    }
    GrammarFile grammar = parsed(file("grammar.json"), json.readerFor(GrammarFile.class));
    HeadwordList headwords = parsedList(file("ngsl-1.2.csv"), HeadwordList::parse);
    TeachingList teachingList =
        parsedList(file("ngsl-1.2-lemmatized-for-teaching.csv"), TeachingList::parse);
    TextsFile texts = parsed(file("texts.json"), json.readerFor(TextsFile.class));
    return new LessonFiles(curriculum, lessons, lexicon, grammar, headwords, teachingList, texts);
  }

  private LessonOfFiles lessonNamed(String lessonId, Map<String, LexiconEntry> entries)
      throws IOException {
    Resource file = file(lessonId + ".json");
    LessonFile lesson = parsed(file, json.readerFor(LessonFile.class));
    if (!lessonId.equals(lesson.id())) {
      throw new IllegalStateException(
          "%s names %s, not %s".formatted(file.getDescription(), lesson.id(), lessonId));
    }
    for (String wordId : lesson.wordIds()) {
      if (!entries.containsKey(wordId)) {
        throw new IllegalStateException(
            "%s names %s, which is not in the lexicon".formatted(file.getDescription(), wordId));
      }
    }
    return new LessonOfFiles(
        lessonId, lesson.theme(), lesson.wordIds().stream().map(entries::get).toList());
  }

  private <T> T parsedList(Resource file, Function<String, T> parse) throws IOException {
    String csv = file.getContentAsString(StandardCharsets.UTF_8);
    try {
      return parse.apply(csv);
    } catch (IllegalArgumentException malformed) {
      throw malformed(file, malformed);
    }
  }

  private <T> T parsed(Resource file, ObjectReader reader) throws IOException {
    byte[] text = file.getContentAsByteArray();
    try {
      refuseNulls(text);
      return reader.with(EnumFeature.FAIL_ON_NUMBERS_FOR_ENUMS).readValue(text);
    } catch (JacksonException | IllegalArgumentException malformed) {
      throw malformed(file, malformed);
    }
  }

  private void refuseNulls(byte[] text) {
    try (JsonParser parser = json.createParser(text)) {
      for (JsonToken token = parser.nextToken(); token != null; token = parser.nextToken()) {
        if (token == JsonToken.VALUE_NULL) {
          throw new IllegalArgumentException(
              "the value at \"%s\" is null".formatted(parser.streamReadContext().pathAsPointer()));
        }
      }
    }
  }

  private Resource file(String name) throws IOException {
    return folder.createRelative(name);
  }

  private static IllegalStateException malformed(Resource file, RuntimeException cause) {
    return new IllegalStateException(file.getDescription() + " is malformed", cause);
  }
}
