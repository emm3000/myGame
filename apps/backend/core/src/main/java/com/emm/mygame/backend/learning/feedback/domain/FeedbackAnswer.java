package com.emm.mygame.backend.learning.feedback.domain;

public record FeedbackAnswer(
    SentenceFeedback feedback,
    String modelId,
    String promptId,
    String servedModel,
    int promptTokens,
    int cachedTokens,
    int completionTokens)
    implements FeedbackEnd {}
