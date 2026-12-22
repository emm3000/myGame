package com.emm.mygame.backend.placement.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import com.emm.mygame.backend.platform.domain.ChoiceIds;
import com.emm.mygame.backend.platform.domain.TextHash;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class PlacementQuestions {

  private static final int CHOICE_COUNT = 4;

  private static final TextHash QUESTION_SEED = new TextHash(0x9e3779b9);

  private static final Comparator<HashedWord> BY_HASH_THEN_WORD =
      Comparator.comparing(HashedWord::hash).thenComparing(hashed -> hashed.word().id());

  private final PlacementWordCatalog words;

  public PlacementQuestions(PlacementWordCatalog words) {
    this.words = words;
  }

  public List<PlacementQuestion> buildQuestions(PlacementSample sample, Scaffold scaffold) {
    Map<String, PlacementWord> wordsById =
        words.findPlacementWords(sample.band()).stream()
            .collect(Collectors.toMap(PlacementWord::id, Function.identity()));
    List<PlacementWord> sampled =
        sample.wordIds().stream().filter(wordsById::containsKey).map(wordsById::get).toList();
    return sampled.stream().map(asked -> questionOf(asked, sampled, scaffold)).toList();
  }

  private PlacementQuestion questionOf(
      PlacementWord asked, List<PlacementWord> sampled, Scaffold scaffold) {
    TextHash seed = TextHash.of(asked.id(), QUESTION_SEED);
    Map<String, HashedWord> othersByMeaning =
        sampled.stream()
            .filter(word -> !word.meaningUnder(scaffold).equals(asked.meaningUnder(scaffold)))
            .map(word -> HashedWord.of(word, seed))
            .sorted(BY_HASH_THEN_WORD)
            .collect(
                Collectors.toMap(
                    hashed -> hashed.word().meaningUnder(scaffold),
                    Function.identity(),
                    (first, _) -> first,
                    LinkedHashMap::new));
    Stream<HashedWord> others = othersByMeaning.values().stream().limit(CHOICE_COUNT - 1);
    List<HashedWord> offered =
        Stream.concat(Stream.of(HashedWord.of(asked, seed)), others)
            .sorted(BY_HASH_THEN_WORD)
            .toList();
    return new PlacementQuestion(asked, choicesOf(offered));
  }

  private static List<PlacementChoice> choicesOf(List<HashedWord> offered) {
    List<String> choiceIds = ChoiceIds.of(offered.stream().map(HashedWord::hash).toList());
    return IntStream.range(0, offered.size())
        .mapToObj(index -> new PlacementChoice(choiceIds.get(index), offered.get(index).word()))
        .toList();
  }

  private record HashedWord(PlacementWord word, TextHash hash) {

    private static HashedWord of(PlacementWord word, TextHash seed) {
      return new HashedWord(word, TextHash.of(word.id(), seed));
    }
  }
}
