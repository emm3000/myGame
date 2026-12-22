package com.emm.mygame.backend.learning.feedback.domain;

public sealed interface FeedbackEnd permits FeedbackAnswer, FeedbackFailure {}
