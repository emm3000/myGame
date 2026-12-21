package com.emm.mygame.backend.content.infrastructure.json;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

class WrittenForms {

  private final TeachingList teachingList;
  private final Map<String, String> offListLemmas;

  WrittenForms(TeachingList teachingList, List<LexiconEntry> lexicon) {
    this.teachingList = teachingList;
    this.offListLemmas = offListLemmasOf(lexicon);
  }

  Reading readingOf(String form, Map<String, String> homographs) {
    String written = HeadwordList.headwordOf(form);
    Set<String> candidates = candidatesOf(written);
    String named = homographs.get(written);
    if (named != null) {
      return candidates.contains(named) ? new KnownWord(named) : new ImpossibleHomograph(named);
    }
    return switch (candidates.size()) {
      case 0 -> new UnknownForm();
      case 1 -> new KnownWord(candidates.iterator().next());
      default -> new UnnamedHomograph();
    };
  }

  private Set<String> candidatesOf(String written) {
    Set<String> candidates = new HashSet<>(teachingList.headwordsOf(written));
    if (offListLemmas.containsKey(written)) {
      candidates.add(offListLemmas.get(written));
    }
    return candidates;
  }

  private static Map<String, String> offListLemmasOf(List<LexiconEntry> lexicon) {
    Map<String, String> lemmas = new HashMap<>();
    for (LexiconEntry entry : lexicon) {
      if (entry.isOffList() != null) {
        String lemma = HeadwordList.headwordOf(entry.lemma());
        Stream.of(List.of(lemma), entry.acceptedForms(), entry.inflectedForms())
            .flatMap(List::stream)
            .forEach(form -> lemmas.put(HeadwordList.headwordOf(form), lemma));
      }
    }
    return Map.copyOf(lemmas);
  }
}
