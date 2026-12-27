package com.emm.mygame.backend.content.infrastructure.json.frames;

import com.emm.mygame.backend.content.infrastructure.json.LexiconEntry;
import com.emm.mygame.backend.content.infrastructure.json.TeachingList;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

class AnswerForms {

  private final Map<String, Set<String>> formsByHeadword = new HashMap<>();

  AnswerForms(TeachingList teachingList) {
    for (Map.Entry<String, Set<String>> headwordsOfForm :
        teachingList.headwordsByForm().entrySet()) {
      for (String headword : headwordsOfForm.getValue()) {
        formsByHeadword
            .computeIfAbsent(headword, _ -> new HashSet<>())
            .add(headwordsOfForm.getKey());
      }
    }
  }

  Set<String> findForms(LexiconEntry word) {
    return Stream.concat(Stream.of(word.lemma()), word.acceptedForms().stream())
        .flatMap(answer -> Stream.of(answer.split(" ")))
        .map(LessonWord::toHeadword)
        .flatMap(this::withItsForms)
        .collect(Collectors.toUnmodifiableSet());
  }

  private Stream<String> withItsForms(String headword) {
    return Stream.concat(
        Stream.of(headword), formsByHeadword.getOrDefault(headword, Set.of()).stream());
  }
}
