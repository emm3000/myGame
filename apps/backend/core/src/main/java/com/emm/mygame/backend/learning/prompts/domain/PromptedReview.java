package com.emm.mygame.backend.learning.prompts.domain;

import java.time.Instant;

public record PromptedReview(String wordId, String lessonId, Instant dueAt, ReviewPrompt prompt) {}
