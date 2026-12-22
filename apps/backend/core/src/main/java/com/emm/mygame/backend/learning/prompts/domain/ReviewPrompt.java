package com.emm.mygame.backend.learning.prompts.domain;

public sealed interface ReviewPrompt permits RecognitionPrompt, RecallPrompt, SentencePrompt {}
