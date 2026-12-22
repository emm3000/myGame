package com.emm.mygame.backend.learning.words.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.words.application.readlearnerwords.ReadLearnerWords;
import com.emm.mygame.backend.learning.words.application.readlearnerwords.ReadLearnerWordsCommand;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReadLearnerWordsController {

  private final ReadLearnerWords readLearnerWords;

  ReadLearnerWordsController(ReadLearnerWords readLearnerWords) {
    this.readLearnerWords = readLearnerWords;
  }

  @GetMapping("/words")
  LearnerWordsResponse readWords(@AuthenticationPrincipal Session session) {
    return LearnerWordsResponse.from(
        readLearnerWords.execute(new ReadLearnerWordsCommand(session.playerId())));
  }
}
