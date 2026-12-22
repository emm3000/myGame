package com.emm.mygame.backend.learning.frames.infrastructure.http;

import com.emm.mygame.backend.account.domain.Session;
import com.emm.mygame.backend.learning.frames.domain.TextReadings;
import com.emm.mygame.backend.learning.overview.application.readlearnersnapshot.ReadLearnerSnapshot;
import com.emm.mygame.backend.learning.overview.application.readlearnersnapshot.ReadLearnerSnapshotCommand;
import com.emm.mygame.backend.learning.overview.domain.LearnerSnapshot;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RegisterReflectionForBinding(TextSpanResponse.class)
class ReadTextController {

  private final ReadLearnerSnapshot readLearnerSnapshot;
  private final TextReadings textReadings;

  ReadTextController(ReadLearnerSnapshot readLearnerSnapshot, TextReadings textReadings) {
    this.readLearnerSnapshot = readLearnerSnapshot;
    this.textReadings = textReadings;
  }

  @GetMapping("/texts/{textId}")
  TextReadingResponse readText(
      @PathVariable String textId, @AuthenticationPrincipal Session session) {
    LearnerSnapshot snapshot =
        readLearnerSnapshot.execute(new ReadLearnerSnapshotCommand(session.playerId()));
    return TextReadingResponse.from(textReadings.readText(textId, snapshot));
  }
}
