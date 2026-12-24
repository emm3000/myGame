package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.core.model.placement.ChoiceId

sealed interface ReviewIntent {

    data object ScreenShown : ReviewIntent

    data object ScreenHidden : ReviewIntent

    data object RetryTapped : ReviewIntent

    data object StartTapped : ReviewIntent

    data object StudyTapped : ReviewIntent

    data object TalkTapped : ReviewIntent

    data class ChoiceChosen(val choice: ChoiceId) : ReviewIntent

    data class AnswerChanged(val answer: String) : ReviewIntent

    data class SupportTapped(val spanIndex: Int) : ReviewIntent

    data object ListenTapped : ReviewIntent

    data object ShowTapped : ReviewIntent

    data object WriteTapped : ReviewIntent

    data object ReadAgainTapped : ReviewIntent

    data class GradeTapped(val grade: SentenceGrade) : ReviewIntent

    data object HintTapped : ReviewIntent

    data object CheckTapped : ReviewIntent

    data object NextTapped : ReviewIntent
}
