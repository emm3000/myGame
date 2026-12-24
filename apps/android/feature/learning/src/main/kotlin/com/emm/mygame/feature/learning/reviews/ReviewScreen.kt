package com.emm.mygame.feature.learning.reviews

import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.control.MyGameTrack
import com.emm.mygame.core.designsystem.frame.MyGameSkeleton
import com.emm.mygame.core.designsystem.frame.MyGameSkeletonBlocks
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSizes
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.LessonBar
import com.emm.mygame.core.ui.LessonPart
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.sentence.SentenceCard
import com.emm.mygame.feature.learning.reviews.sitting.LessonReady
import com.emm.mygame.feature.learning.reviews.sitting.ReviewEnd

@Composable
internal fun ReviewScreen(
    state: ReviewUiState,
    onIntent: (ReviewIntent) -> Unit,
    navigation: ReviewNavigation,
    modifier: Modifier = Modifier,
    dealt: DealtReviews = DealtReviews.AllDue,
) {
    val scroll: ScrollState = rememberReviewScroll(state)
    val isOfLesson: Boolean = dealt is DealtReviews.OfLesson
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MyGameTheme.colors.surface)
            .safeDrawingPadding(),
    ) {
        if (isOfLesson) {
            LessonBar(part = LessonPart.Reviews, filled = state.lessonProgress(), onClose = navigation.onClose)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step6),
            modifier = Modifier
                .weight(1f)
                .then(if (state.isAwaitingGrade) Modifier.followingItsEnd(scroll) else Modifier)
                .verticalScroll(scroll)
                .padding(horizontal = MyGameSpacing.step4)
                .padding(top = if (isOfLesson) MyGameSpacing.step4 else MyGameSpacing.step8)
                .padding(bottom = MyGameSpacing.step8),
        ) {
            ReviewHeader(dueCount = (state as? ReviewUiState.Reviewing)?.dueCount)
            MyGameSkeleton(
                isLoading = state == ReviewUiState.Loading,
                loadingLabel = chromeResource(R.string.review_loading).spoken,
                blocks = reviewBlocks,
            ) {
                ReviewState(state = state, dealt = dealt, onIntent = onIntent)
            }
            ReviewWayOn(state = state, dealt = dealt, onIntent = onIntent, navigation = navigation)
        }
    }
}

private fun ReviewUiState.lessonProgress(): Float = when (this) {
    ReviewUiState.Loading, ReviewUiState.Failed -> 0f
    ReviewUiState.NoCards, is ReviewUiState.NothingDue, is ReviewUiState.LessonReady -> 1f
    is ReviewUiState.Reviewing -> progress()
}

private fun ReviewUiState.Reviewing.progress(): Float {
    val done: Int = walked + if (isRated) 1 else 0
    return done.toFloat() / (walked + dueCount)
}

@Composable
private fun ReviewState(
    state: ReviewUiState,
    dealt: DealtReviews,
    onIntent: (ReviewIntent) -> Unit,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    when (state) {
        ReviewUiState.Loading -> Unit
        ReviewUiState.Failed -> MyGameErrorBanner(
            message = copy.chrome(R.string.review_failed),
            actionLabel = copy.chrome(R.string.review_retry),
            onAction = { onIntent(ReviewIntent.RetryTapped) },
        )
        ReviewUiState.NoCards -> ReviewEnd(line = copy.chrome(dealt.noCardsLine()))
        is ReviewUiState.NothingDue -> ReviewEnd(
            line = copy.chrome(if (state.isReviewDue) R.string.review_due_again else dealt.nothingDueLine()),
            heldLine = copy.chrome(if (state.isReviewDue) dealt.nothingDueLine() else R.string.review_due_again),
            sitting = state.sitting,
        )
        is ReviewUiState.LessonReady -> LessonReady(ready = state)
        is ReviewUiState.Reviewing -> Reviewing(reviewing = state, dealt = dealt, onIntent = onIntent)
    }
}

@StringRes
private fun DealtReviews.noCardsLine(): Int = when (this) {
    DealtReviews.AllDue -> R.string.review_no_cards
    is DealtReviews.OfLesson -> R.string.review_lesson_nothing_due
}

@StringRes
private fun DealtReviews.nothingDueLine(): Int = when (this) {
    DealtReviews.AllDue -> R.string.review_nothing_due
    is DealtReviews.OfLesson -> R.string.review_lesson_nothing_due
}

private val reviewBlocks: MyGameSkeletonBlocks = MyGameSkeletonBlocks(
    listOf(MyGameSizes.control, MyGameSizes.placeCard, MyGameSizes.thumbnail, MyGameSizes.action),
)

@Composable
private fun Reviewing(
    reviewing: ReviewUiState.Reviewing,
    dealt: DealtReviews,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val card: ReviewUiState.ReviewCard = reviewing.card
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        if (dealt == DealtReviews.AllDue) ReviewProgress(filled = reviewing.progress())
        if (reviewing.isBackInDoubt) InDoubtLine(card = card)
        when (card) {
            is ReviewUiState.ReviewCard.Recognition ->
                RecognitionCard(card = card, reviewing = reviewing, onIntent = onIntent)
            is ReviewUiState.ReviewCard.Recall ->
                RecallCard(card = card, reviewing = reviewing, onIntent = onIntent)
            is ReviewUiState.ReviewCard.Sentence ->
                SentenceCard(card = card, reviewing = reviewing, onIntent = onIntent)
        }
        if (card.isHintable && !reviewing.isRated) {
            HintLine(hint = card.hint, isBusy = reviewing.isBusy, onIntent = onIntent)
        }
    }
}

@Composable
private fun InDoubtLine(card: ReviewUiState.ReviewCard, modifier: Modifier = Modifier) {
    val line: Int = card.inDoubtLine() ?: return
    MyGameInlineAlert(message = fixedCopyResource(line), modifier = modifier)
}

@StringRes
private fun ReviewUiState.ReviewCard.inDoubtLine(): Int? = when (this) {
    is ReviewUiState.ReviewCard.Recall -> R.string.review_recall_in_doubt
    is ReviewUiState.ReviewCard.Recognition -> R.string.review_recognition_in_doubt
    is ReviewUiState.ReviewCard.Sentence -> null
}

@Composable
private fun ReviewHeader(dueCount: Int?, modifier: Modifier = Modifier) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1),
        itemVerticalAlignment = Alignment.Bottom,
        modifier = modifier.fillMaxWidth(),
    ) {
        MyGameText(
            label = chromeResource(R.string.review_title),
            style = MyGameTypography.heading,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        dueCount?.let { count: Int ->
            MyGameText(
                label = chromeResource(R.string.review_due_count, "count" to count.toString()),
                style = MyGameTypography.meta,
                color = MyGameTheme.colors.inkMuted,
            )
        }
    }
}

@Composable
private fun ReviewProgress(filled: Float, modifier: Modifier = Modifier) {
    MyGameTrack(
        filled = filled,
        color = MyGameTheme.colors.ink,
        modifier = modifier.semantics { progressBarRangeInfo = ProgressBarRangeInfo(filled, 0f..1f) },
    )
}
