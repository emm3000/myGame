package com.emm.mygame.ai.contentreview.domain

sealed interface Grade {
    data object Match : Grade

    data class Miss(val answer: Verdict) : Grade

    data object Unanswered : Grade
}
