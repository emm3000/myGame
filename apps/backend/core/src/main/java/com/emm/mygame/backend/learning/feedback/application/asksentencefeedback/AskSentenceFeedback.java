package com.emm.mygame.backend.learning.feedback.application.asksentencefeedback;

import com.emm.mygame.backend.learning.feedback.domain.FeedbackEnd;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequest;
import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequestRepository;
import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedbackService;
import org.springframework.stereotype.Service;

@Service
public class AskSentenceFeedback {

  private final SentenceFeedbackService service;
  private final FeedbackRequestRepository requests;

  public AskSentenceFeedback(SentenceFeedbackService service, FeedbackRequestRepository requests) {
    this.service = service;
    this.requests = requests;
  }

  public FeedbackEnd execute(AskSentenceFeedbackCommand command) {
    FeedbackRequest request = command.request();
    FeedbackEnd end = service.ask(request.sentence());
    requests.recordEnd(request.id(), end);
    return end;
  }
}
