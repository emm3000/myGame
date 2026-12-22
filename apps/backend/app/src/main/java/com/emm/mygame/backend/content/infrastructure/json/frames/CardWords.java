package com.emm.mygame.backend.content.infrastructure.json.frames;

import com.emm.mygame.backend.content.infrastructure.json.HeadwordList;
import com.emm.mygame.backend.content.infrastructure.json.LessonFiles;
import com.emm.mygame.backend.content.infrastructure.json.LexiconEntry;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

class CardWords {

  private final WrittenForms writtenForms;
  private final Map<String, List<String>> wordIdsByHeadword;

  CardWords(LessonFiles files) {
    this.writtenForms = new WrittenForms(files.teachingList(), files.lexicon());
    this.wordIdsByHeadword =
        files.lessons().stream()
            .flatMap(lesson -> lesson.words().stream())
            .collect(
                Collectors.groupingBy(
                    word -> HeadwordList.lowerCased(word.lemma()),
                    Collectors.mapping(LexiconEntry::id, Collectors.toUnmodifiableList())));
  }

  Optional<String> findWordId(
      String form, Map<String, String> homographs, List<String> noCardSense) {
    if (noCardSense.contains(HeadwordList.lowerCased(form))) {
      return Optional.empty();
    }
    return switch (writtenForms.readForm(form, homographs)) {
      case KnownWord(String headword) -> onlyCardOf(headword);
      case UnknownForm _, UnnamedHomograph _, ImpossibleHomograph _ -> Optional.empty();
    };
  }

  private Optional<String> onlyCardOf(String headword) {
    List<String> wordIds = wordIdsByHeadword.getOrDefault(headword, List.of());
    return wordIds.size() == 1 ? Optional.of(wordIds.getFirst()) : Optional.empty();
  }
}
