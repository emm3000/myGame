package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.learning.curriculum.domain.LessonCatalog;
import com.emm.mygame.backend.learning.curriculum.domain.LessonWord;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.frames.domain.FrameCatalog;
import com.emm.mygame.backend.learning.retention.domain.KeptWordRule;
import com.emm.mygame.backend.learning.retention.domain.WordRetention;
import com.emm.mygame.backend.learning.retention.domain.WordStanding;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class LearnerWordsRule {

  private static final int LEARNED_LAST_WORDS = 2;

  private final LessonCatalog lessons;
  private final FrameCatalog frames;
  private final KeptWordRule keptWordRule;
  private final WordsToWorkOnTerms toWorkOnTerms;

  public LearnerWordsRule(
      LessonCatalog lessons,
      FrameCatalog frames,
      KeptWordRule keptWordRule,
      WordsToWorkOnTerms toWorkOnTerms) {
    this.lessons = lessons;
    this.frames = frames;
    this.keptWordRule = keptWordRule;
    this.toWorkOnTerms = toWorkOnTerms;
  }

  public LearnerWords showWords(StoredLearnerWords stored, Instant readAt) {
    List<StudiedWord> studied = findStudiedWords(stored.cards());
    List<HeldCard> held = studied.stream().map(StudiedWord::held).toList();
    var retention = new WordRetention(held);
    Set<String> keptWordIds = keptWordRule.chooseKeptWordIds(held, readAt);
    List<StudiedWord> shown =
        studied.stream()
            .filter(studiedWord -> !keptWordIds.contains(studiedWord.wordId()))
            .toList();
    return new LearnerWords(
        shown.stream()
            .map(studiedWord -> describe(studiedWord.lessonWord(), stored.scaffold(), retention))
            .toList(),
        WordsToWorkOn.choose(
            studied.stream().map(StudiedWord::card).toList(), keptWordIds, toWorkOnTerms),
        findLearnedLast(shown, retention),
        KeptCounts.count(keptWordIds, retention));
  }

  private List<StudiedWord> findStudiedWords(List<CardWithReviews> cards) {
    Map<String, CardWithReviews> cardsByWordId =
        cards.stream().collect(Collectors.toMap(card -> card.held().wordId(), Function.identity()));
    return lessons.lessons().stream()
        .flatMap(lesson -> lesson.words().stream())
        .filter(word -> cardsByWordId.containsKey(word.id()))
        .map(word -> new StudiedWord(word, cardsByWordId.get(word.id())))
        .toList();
  }

  private LearnerWord describe(LessonWord word, Scaffold scaffold, WordRetention retention) {
    return new LearnerWord(
        word.id(),
        retention.findStanding(word.id()),
        word.acceptedForms().getFirst(),
        word.meaningUnder(scaffold),
        readAnchorFrame(word));
  }

  private List<SentenceSpan> readAnchorFrame(LessonWord word) {
    return frames.findTokensOrWholeFrame(word.id(), word.anchorFrame().frame()).stream()
        .map(token -> SentenceSpan.from(token, word.id()))
        .toList();
  }

  private static List<String> findLearnedLast(List<StudiedWord> shown, WordRetention retention) {
    return shown.stream()
        .map(StudiedWord::held)
        .filter(held -> retention.findStanding(held.wordId()) == WordStanding.RETAINED)
        .map(held -> new LearnedWord(held.wordId(), held.card().retainedAt().orElseThrow()))
        .sorted(LearnedWord.LATEST_PROOF_FIRST)
        .limit(LEARNED_LAST_WORDS)
        .map(LearnedWord::wordId)
        .toList();
  }
}
