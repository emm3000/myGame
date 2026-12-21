package com.emm.mygame.backend.content.infrastructure.json;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

record GrammarFile(List<Structure> structures, List<IrregularVerb> irregularVerbs) {

  enum CefrjLevel {
    @JsonProperty("Pre-A1")
    PRE_A1,
    @JsonProperty("A1.1")
    A1_1,
    @JsonProperty("A1.2")
    A1_2,
    @JsonProperty("A1.3")
    A1_3,
    @JsonProperty("A2.1")
    A2_1,
    @JsonProperty("A2.2")
    A2_2,
    @JsonProperty("B1.1")
    B1_1,
    @JsonProperty("B1.2")
    B1_2,
    @JsonProperty("B2.1")
    B2_1,
    @JsonProperty("B2.2")
    B2_2
  }

  record Structure(
      String name,
      CefrjLevel cefr,
      String cefrjItem,
      String admittingLessonId,
      List<String> frameWords,
      List<String> inflections) {

    Structure {
      RequiredText.require("name", name);
      if (cefr == null) {
        throw new IllegalArgumentException("a structure needs a cefr");
      }
      if (cefr != CefrjLevel.PRE_A1 && cefrjItem == null) {
        throw new IllegalArgumentException("a structure above Pre-A1 names its cefrjItem");
      }
      if ("".equals(cefrjItem)) {
        throw new IllegalArgumentException("cefrjItem is blank");
      }
      RequiredText.require("admittingLessonId", admittingLessonId);
      frameWords = RequiredText.copyOf("frameWords", frameWords);
      inflections = RequiredText.copyOf("inflections", inflections);
    }
  }

  record IrregularVerb(String lemma, String past, String pastParticiple) {

    IrregularVerb {
      RequiredText.require("lemma", lemma);
      RequiredText.require("past", past);
      RequiredText.require("pastParticiple", pastParticiple);
    }
  }

  GrammarFile {
    if (structures == null || structures.isEmpty()) {
      throw new IllegalArgumentException("a grammar needs a structure");
    }
    if (irregularVerbs == null) {
      throw new IllegalArgumentException("a grammar needs irregularVerbs");
    }
    structures = List.copyOf(structures);
    irregularVerbs = List.copyOf(irregularVerbs);
  }

  List<String> frameWords() {
    return structures.stream().flatMap(structure -> structure.frameWords().stream()).toList();
  }
}
