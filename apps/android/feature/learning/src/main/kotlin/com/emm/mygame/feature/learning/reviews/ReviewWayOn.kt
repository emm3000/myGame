package com.emm.mygame.feature.learning.reviews

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import com.emm.mygame.core.designsystem.navigation.MyGameWayOn
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.sentence.SentenceGradeChoices
import com.emm.mygame.feature.learning.reviews.sitting.EndWaysOn
import com.emm.mygame.feature.learning.reviews.sitting.GoHomeWayOn

@Composable
internal fun ReviewWayOn(
    state: ReviewUiState,
    dealt: DealtReviews,
    onIntent: (ReviewIntent) -> Unit,
    navigation: ReviewNavigation,
) {
    when (state) {
        ReviewUiState.Loading, ReviewUiState.Failed -> Unit
        is ReviewUiState.Reviewing -> ReviewingWayOn(reviewing = state, onIntent = onIntent)
        ReviewUiState.NoCards, is ReviewUiState.LessonReady -> GoHomeWayOn(onHomeOpen = navigation.onHomeOpen)
        is ReviewUiState.NothingDue ->
            EndWaysOn(end = state, onIntent = onIntent, navigation = navigation, dealt = dealt)
    }
}

@Composable
private fun ReviewingWayOn(reviewing: ReviewUiState.Reviewing, onIntent: (ReviewIntent) -> Unit) {
    val sentence: ReviewUiState.ReviewCard.Sentence? = reviewing.card as? ReviewUiState.ReviewCard.Sentence
    val compared: ReviewUiState.SentenceStage.Compared? = sentence?.stage as? ReviewUiState.SentenceStage.Compared
    if (compared != null && !reviewing.isRated) {
        return SentenceGradeChoices(word = compared.comparison.word, reviewing = reviewing, onIntent = onIntent)
    }
    val intent: ReviewIntent = reviewing.goIntent()
    val focus: FocusManager = LocalFocusManager.current
    val step: ReviewUiState.ReviewStep = reviewing.step
    MyGameWayOn(
        label = fixedLabel(goLabelOf(reviewing)),
        isBusy = reviewing.isBusy,
        busyDescription = waitingLabel(),
        onClick = {
            if (intent == ReviewIntent.CheckTapped) focus.clearFocus()
            onIntent(intent)
        },
        modifier = if (step.pushesItsButtonDown()) Modifier.revealedOnce(step) else Modifier,
        blockedReason = reviewing.card.blockOf()?.takeUnless { reviewing.isRated }?.let { reason: Int ->
            fixedLabel(reason)
        },
        verdict = { ReviewStepLine(reviewing = reviewing, onIntent = onIntent) },
    )
}

private fun ReviewUiState.ReviewStep.pushesItsButtonDown(): Boolean =
    this is ReviewUiState.ReviewStep.Correct && (frame != null || retainedLesson != null)

@StringRes
private fun goLabelOf(reviewing: ReviewUiState.Reviewing): Int = when {
    reviewing.isRated -> R.string.review_next_card
    reviewing.step == ReviewUiState.ReviewStep.Checking -> R.string.review_checking
    reviewing.goIntent() == ReviewIntent.WriteTapped -> R.string.review_sentence_start
    else -> R.string.review_check
}

@StringRes
private fun ReviewUiState.ReviewCard.blockOf(): Int? = when (this) {
    is ReviewUiState.ReviewCard.Recall -> R.string.review_check_empty.takeIf { typed.isEmpty() }
    is ReviewUiState.ReviewCard.Recognition -> R.string.review_check_no_choice.takeIf { chosen == null }
    is ReviewUiState.ReviewCard.Sentence -> R.string.review_check_empty.takeIf {
        stage == ReviewUiState.SentenceStage.Writing && typed.isBlank()
    }
}

@Composable
private fun waitingLabel(): MyGameLabel = chromeResource(R.string.review_waiting)
