package com.emm.mygame.backend.learning.reviews.domain;

import com.emm.mygame.backend.learning.curriculum.domain.Lesson;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.memory.domain.MemoryCard;
import com.emm.mygame.backend.platform.domain.ChoiceIds;
import com.emm.mygame.backend.platform.domain.TextHash;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record RecognitionChoices(Lesson lesson, Set<String> heldWordIds) {

  private static final int MAXIMUM_CHOICES = 5;

  private static final Comparator<HashedWord> BY_HASH_THEN_WORD =
      Comparator.comparing(HashedWord::hash).thenComparing(hashed -> hashed.word().id());

  public RecognitionChoices {
    heldWordIds = Set.copyOf(heldWordIds);
  }

  public List<RecognitionChoice> offerChoices(LessonWord asked, MemoryCard card) {
    Instant key = card.keyInstant();
    Stream<HashedWord> others =
        lesson.words().stream()
            .filter(word -> !word.id().equals(asked.id()) && heldWordIds.contains(word.id()))
            .map(word -> HashedWord.of(word, key))
            .sorted(BY_HASH_THEN_WORD)
            .limit(MAXIMUM_CHOICES - 1);
    List<HashedWord> offered =
        Stream.concat(Stream.of(HashedWord.of(asked, key)), others)
            .sorted(BY_HASH_THEN_WORD)
            .toList();
    List<String> choiceIds = ChoiceIds.of(offered.stream().map(HashedWord::hash).toList());
    return IntStream.range(0, offered.size())
        .mapToObj(index -> new RecognitionChoice(choiceIds.get(index), offered.get(index).word()))
        .toList();
  }

  private record HashedWord(LessonWord word, TextHash hash) {

    private static HashedWord of(LessonWord word, Instant key) {
      return new HashedWord(word, TextHash.of(word.id(), key));
    }
  }
}
