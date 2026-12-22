package com.emm.mygame.backend.learning.words.application.readlearnerwords;

import com.emm.mygame.backend.learning.words.domain.LearnerWords;
import com.emm.mygame.backend.learning.words.domain.LearnerWordsReader;
import com.emm.mygame.backend.learning.words.domain.LearnerWordsRule;
import com.emm.mygame.backend.learning.words.domain.StoredLearnerWords;
import com.emm.mygame.backend.learning.words.domain.WordsToWorkOnTerms;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class ReadLearnerWords {

  private final LearnerWordsReader learnerWords;
  private final LearnerWordsRule rule;
  private final WordsToWorkOnTerms toWorkOnTerms;
  private final Clock clock;

  public ReadLearnerWords(
      LearnerWordsReader learnerWords,
      LearnerWordsRule rule,
      WordsToWorkOnTerms toWorkOnTerms,
      Clock clock) {
    this.learnerWords = learnerWords;
    this.rule = rule;
    this.toWorkOnTerms = toWorkOnTerms;
    this.clock = clock;
  }

  public LearnerWords execute(ReadLearnerWordsCommand command) {
    Instant readAt = clock.instant();
    StoredLearnerWords stored =
        learnerWords.find(command.playerId(), toWorkOnTerms.lastReviews()).orElseThrow();
    return rule.showWords(stored, readAt);
  }
}
