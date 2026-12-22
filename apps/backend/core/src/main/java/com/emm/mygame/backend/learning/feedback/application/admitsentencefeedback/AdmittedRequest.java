package com.emm.mygame.backend.learning.feedback.application.admitsentencefeedback;

import com.emm.mygame.backend.learning.feedback.domain.FeedbackRequest;

public record AdmittedRequest(FeedbackRequest request) implements FeedbackAdmission {}
