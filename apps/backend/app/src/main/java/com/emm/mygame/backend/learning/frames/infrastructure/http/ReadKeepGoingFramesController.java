package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.frames.domain.KeepGoingWords;
import com.emm.mygame.backend.learning.overview.application.readlearnersnapshot.ReadLearnerSnapshot;
import com.emm.mygame.backend.learning.overview.application.readlearnersnapshot.ReadLearnerSnapshotCommand;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RegisterReflectionForBinding(FrameSpanResponse.class)
class ReadKeepGoingFramesController {

  private final ReadLearnerSnapshot readLearnerSnapshot;
  private final KeepGoingWords keepGoingWords;

  ReadKeepGoingFramesController(
      ReadLearnerSnapshot readLearnerSnapshot, KeepGoingWords keepGoingWords) {
    this.readLearnerSnapshot = readLearnerSnapshot;
    this.keepGoingWords = keepGoingWords;
  }

  @GetMapping("/frames")
  KeepGoingFramesResponse readFrames(@AuthenticationPrincipal Session session) {
    LearnerSnapshot snapshot =
        readLearnerSnapshot.execute(new ReadLearnerSnapshotCommand(session.playerId()));
    return KeepGoingFramesResponse.from(keepGoingWords.offerWords(snapshot));
  }
}
