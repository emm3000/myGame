package com.emm.mygame.backend.content.infrastructure.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties("irregularVerbs")
record GrammarFile(List<Structure> structures) {

  @JsonIgnoreProperties({"name", "cefr", "cefrjItem", "admittingLessonId", "inflections"})
  record Structure(List<String> frameWords) {

    Structure {
      frameWords = List.copyOf(frameWords);
    }
  }

  GrammarFile {
    structures = List.copyOf(structures);
  }

  List<String> frameWords() {
    return structures.stream().flatMap(structure -> structure.frameWords().stream()).toList();
  }
}
