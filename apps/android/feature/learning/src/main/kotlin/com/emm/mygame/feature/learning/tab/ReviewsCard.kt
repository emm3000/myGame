package com.emm.mygame.feature.learning.tab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameButton
import com.emm.mygame.core.designsystem.control.MyGameOutlinedDoor
import com.emm.mygame.core.designsystem.frame.MyGameCard
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.formatQuantity
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.learning.R

@Composable
internal fun ReviewsCard(
    reviews: ReviewTabUiState.Reviews,
    navigation: ReviewTabNavigation,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    MyGameCard(modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3),
            modifier = Modifier.padding(vertical = MyGameSpacing.step3),
        ) {
            CardHeading(label = copy.headingOf(reviews))
            when (reviews) {
                is ReviewTabUiState.Reviews.Due -> DueReviews(due = reviews, navigation = navigation)
                is ReviewTabUiState.Reviews.NoneDue ->
                    reviews.nextReview?.let { next: ReviewTabUiState.NextReview -> CardLine(copy.nextReviewOf(next)) }
                ReviewTabUiState.Reviews.NoWords -> NoWords(onHomeOpen = navigation.onHomeOpen)
            }
        }
    }
}

@Composable
private fun DueReviews(due: ReviewTabUiState.Reviews.Due, navigation: ReviewTabNavigation) {
    val copy: PlayerCopy = rememberPlayerCopy()
    if (due.formats.isNotEmpty()) {
        CardLine(label = MyGameLabel(text = copy.formatsLineOf(due.formats), translation = null))
    }
    MyGameButton(
        label = copy.chrome(if (due.readFirst == null) R.string.review_start else R.string.review_tab_read_words),
        isBusy = false,
        busyDescription = copy.chrome(R.string.review_waiting),
        onClick = { due.readFirst?.let(navigation.onLessonOpen) ?: navigation.onReviewsOpen() },
    )
}

@Composable
private fun NoWords(onHomeOpen: () -> Unit) {
    val copy: PlayerCopy = rememberPlayerCopy()
    CardLine(label = MyGameLabel(text = copy.fixedCopy(R.string.review_tab_empty), translation = null))
    MyGameOutlinedDoor(label = copy.chrome(R.string.review_tab_go_home), onClick = onHomeOpen)
}

@Composable
private fun CardHeading(label: MyGameLabel, modifier: Modifier = Modifier) {
    MyGameText(
        label = label,
        style = MyGameTypography.heading,
        color = MyGameTheme.colors.ink,
        modifier = modifier.semantics(mergeDescendants = true) { heading() },
    )
}

@Composable
private fun CardLine(label: MyGameLabel, modifier: Modifier = Modifier) {
    MyGameText(
        label = label,
        style = MyGameTypography.body,
        color = MyGameTheme.colors.inkMuted,
        modifier = modifier,
    )
}

private fun PlayerCopy.headingOf(reviews: ReviewTabUiState.Reviews): MyGameLabel = when (reviews) {
    is ReviewTabUiState.Reviews.Due ->
        chrome(R.string.review_tab_due, "count" to formatQuantity(reviews.count.toLong()))
    is ReviewTabUiState.Reviews.NoneDue, ReviewTabUiState.Reviews.NoWords -> chrome(R.string.review_tab_none_due)
}
