package com.emm.mygame.backend.learning.reviews.application.submitreviewanswer;

public sealed interface AnsweredReview
    permits ComparedAnswer, NearMissAnswer, RatedAnswer, SameSentenceAnswer {}
