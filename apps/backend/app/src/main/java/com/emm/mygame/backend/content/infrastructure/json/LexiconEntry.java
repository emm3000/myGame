package com.emm.mygame.backend.content.infrastructure.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties({
  "partOfSpeech",
  "frames",
  "acceptedForms",
  "homographs",
  "isOffList",
  "inflectedForms"
})
record LexiconEntry(String id, String lemma, Gloss gloss, String definition, String source) {

  record Gloss(String es) {}

  LexiconEntry {
    if (id == null || lemma == null || gloss == null) {
      throw new IllegalArgumentException("a word needs an id, a lemma and a gloss");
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
