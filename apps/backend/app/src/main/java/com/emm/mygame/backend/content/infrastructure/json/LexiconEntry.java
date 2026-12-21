package com.emm.mygame.backend.content.infrastructure.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Set;

@JsonIgnoreProperties({
  "partOfSpeech",
  "frames",
  "acceptedForms",
  "homographs",
  "isOffList",
  "inflectedForms"
})
record LexiconEntry(String id, String lemma, Gloss gloss, String definition, String source) {

  private static final Set<String> SOURCES = Set.of("phave", "phrase", "work");

  record Gloss(String es) {

    Gloss {
      if ("".equals(es)) {
        throw new IllegalArgumentException("a word has a blank Spanish gloss");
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
    if (source != null && !SOURCES.contains(source)) {
      throw new IllegalArgumentException("unknown source " + source);
    }
  }

  boolean isGlossedAndDefined() {
    return gloss.es() != null && definition != null;
  }

  boolean isUnit() {
    return lemma.contains(" ");
  }

  boolean isWorkWord() {
    return "work".equals(source);
  }
}
