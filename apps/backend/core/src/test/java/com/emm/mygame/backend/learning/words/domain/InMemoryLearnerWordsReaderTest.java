package com.emm.mygame.backend.learning.words.domain;

import com.emm.mygame.backend.account.domain.PlayerId;
import com.emm.mygame.backend.learning.domain.HeldCard;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import java.util.List;

class InMemoryLearnerWordsReaderTest extends LearnerWordsReaderContractTest {

  private final InMemoryLearnerWordsReader words = new InMemoryLearnerWordsReader();

  @Override
  protected LearnerWordsReader words() {
    return words;
  }

  @Override
  protected void register(PlayerId playerId, Scaffold scaffold) {
    words.register(playerId, scaffold);
  }

  @Override
  protected void hold(PlayerId playerId, List<HeldCard> cards) {
    words.hold(playerId, cards);
  }

  @Override
  protected void log(PlayerId playerId, String wordId, List<LoggedRating> reviews) {
    words.log(playerId, wordId, reviews);
  }
}
