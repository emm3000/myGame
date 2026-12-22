package com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback;

import com.emm.mygame.backend.learning.feedback.domain.SentenceFeedback;

public record StoredFeedback(SentenceFeedback feedback) implements FeedbackAdmission {}
