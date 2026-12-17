package com.emm.mygame.feature.learning.reviews

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import com.emm.mygame.core.designsystem.control.MyGameGoOutlinedButton
import com.emm.mygame.core.designsystem.navigation.MyGameWayOn
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.sentence.SentenceGradeChoices

@Composable
internal fun ReviewWayOn(state: ReviewUiState, onIntent: (ReviewIntent) -> Unit, onHomeOpen: () -> Unit) {
    when (state) {
        ReviewUiState.Loading, ReviewUiState.Failed -> Unit
        is ReviewUiState.Reviewing -> ReviewingWayOn(reviewing = state, onIntent = onIntent)
        ReviewUiState.NoCards, is ReviewUiState.LessonReady -> GoHomeWayOn(onHomeOpen = onHomeOpen)
        is ReviewUiState.NothingDue -> EndWayOn(end = state, onIntent = onIntent, onHomeOpen = onHomeOpen)
    }
}

@Composable
private fun GoHomeWayOn(onHomeOpen: () -> Unit, modifier: Modifier = Modifier) {
    MyGameWayOn(
        label = chromeResource(R.string.review_go_home),
        isBusy = false,
        busyDescription = waitingLabel(),
        onClick = onHomeOpen,
        modifier = modifier,
    )
}

@Composable
private fun EndWayOn(
    end: ReviewUiState.NothingDue,
    onIntent: (ReviewIntent) -> Unit,
    onHomeOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        GoHomeWayOn(onHomeOpen = onHomeOpen)
        if (end.isReviewDue) {
            MyGameGoOutlinedButton(
                label = chromeResource(R.string.review_start),
                isBusy = false,
                busyDescription = waitingLabel(),
                onClick = { onIntent(ReviewIntent.StartTapped) },
            )
        }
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
    MyGameWayOn(
        label = fixedLabel(goLabelOf(reviewing)),
        isBusy = reviewing.isBusy,
        busyDescription = waitingLabel(),
        onClick = {
            if (intent == ReviewIntent.CheckTapped) focus.clearFocus()
            onIntent(intent)
        },
        blockedReason = reviewing.card.blockOf()?.takeUnless { reviewing.isRated }?.let { reason: Int ->
            fixedLabel(reason)
        },
        verdict = { ReviewStepLine(reviewing = reviewing, onIntent = onIntent) },
    )
}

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
