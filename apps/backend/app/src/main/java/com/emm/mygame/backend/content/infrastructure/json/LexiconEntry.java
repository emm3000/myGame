package com.emm.mygame.backend.content.infrastructure.json;

import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

record LexiconEntry(
    String id,
    String lemma,
    PartOfSpeech partOfSpeech,
    List<LexiconFrame> frames,
    Gloss gloss,
    String definition,
    List<String> acceptedForms,
    Map<String, String> homographs,
    OffListMark isOffList,
    List<String> inflectedForms,
    Source source) {

  private static final int MAXIMUM_FRAMES = 3;

  enum PartOfSpeech {
    @JsonProperty("noun")
    NOUN,
    @JsonProperty("verb")
    VERB,
    @JsonProperty("adjective")
    ADJECTIVE,
    @JsonProperty("adverb")
    ADVERB,
    @JsonProperty("phrase")
    PHRASE
  }

  enum Source {
    @JsonProperty("phave")
    PHAVE,
    @JsonProperty("phrase")
    PHRASE,
    @JsonProperty("work")
    WORK
  }

  record Gloss(String es) {

    Gloss {
      if ("".equals(es)) {
        throw new IllegalArgumentException("a word has a blank Spanish gloss");
      }
    }
  }

  record OffListMark(boolean isOffList) {

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    OffListMark {
      if (!isOffList) {
        throw new IllegalArgumentException("isOffList is false, and a listed word leaves it out");
      }
    }
  }

  LexiconEntry {
    if (id == null || lemma == null || gloss == null) {
      throw new IllegalArgumentException("a word needs an id, a lemma and a gloss");
    }
    if (id.isEmpty() || lemma.isEmpty() || "".equals(definition)) {
      throw new IllegalArgumentException("a word has a blank id, lemma or definition");
    }
    if (partOfSpeech == null) {
      throw new IllegalArgumentException("a word needs a partOfSpeech");
    }
    if ((source == Source.PHRASE) != (partOfSpeech == PartOfSpeech.PHRASE)) {
      throw new IllegalArgumentException("a phrase unit, and only a phrase unit, is a phrase");
    }
    if (inflectedForms != null && inflectedForms.isEmpty()) {
      throw new IllegalArgumentException("inflectedForms is empty");
    }
    frames = anchorFirst(frames);
    acceptedForms = textsOrNone("acceptedForms", acceptedForms);
    inflectedForms = textsOrNone("inflectedForms", inflectedForms);
    homographs = homographs == null ? Map.of() : Map.copyOf(homographs);
    if (homographs.containsKey("") || homographs.containsValue("")) {
      throw new IllegalArgumentException("homographs holds a blank text");
    }
  }

  boolean isGlossedAndDefined() {
    return gloss.es() != null && definition != null;
  }

  boolean isUnit() {
    return LessonWord.isUnitLemma(lemma);
  }

  boolean isWorkWord() {
    return source == Source.WORK;
  }

  private static List<LexiconFrame> anchorFirst(List<LexiconFrame> frames) {
    if (frames == null || frames.isEmpty()) {
      throw new IllegalArgumentException("a word needs a frame");
    }
    if (frames.size() > MAXIMUM_FRAMES) {
      throw new IllegalArgumentException(
          "a word has %d frames, over the %d it may hold".formatted(frames.size(), MAXIMUM_FRAMES));
    }
    if (frames.getFirst().namesLesson()) {
      throw new IllegalArgumentException("the first frame of a word names a lesson");
    }
    if (!frames.stream().skip(1).allMatch(LexiconFrame::namesLesson)) {
      throw new IllegalArgumentException("a later frame of a word names no lesson");
    }
    return List.copyOf(frames);
  }

  private static List<String> textsOrNone(String field, List<String> texts) {
    return texts == null ? List.of() : RequiredText.copyOf(field, texts);
  }
}
