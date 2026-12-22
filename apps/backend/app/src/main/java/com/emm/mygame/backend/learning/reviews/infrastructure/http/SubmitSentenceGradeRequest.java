package com.emm.mygame.backend.learning.reviews.infrastructure.http;

import jakarta.validation.constraints.NotNull;

record SubmitSentenceGradeRequest(@NotNull WireSentenceGrade grade) {}
