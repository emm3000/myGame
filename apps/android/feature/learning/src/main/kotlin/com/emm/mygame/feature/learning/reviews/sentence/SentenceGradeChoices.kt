package com.emm.mygame.feature.learning.reviews.sentence

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewStepLine
import com.emm.mygame.feature.learning.reviews.ReviewUiState

@Composable
internal fun SentenceGradeChoices(
    word: String,
    reviewing: ReviewUiState.Reviewing,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier.fillMaxWidth()) {
        ReviewStepLine(reviewing = reviewing, onIntent = onIntent)
        MyGameText(
            text = fixedCopyResource(R.string.review_grade_prompt, "word" to word),
            style = MyGameTypography.title,
            color = MyGameTheme.colors.ink,
        )
        SentenceGrade.entries.forEach { grade: SentenceGrade ->
            MyGameOutlinedButton(
                label = fixedLabel(gradeLabelOf(grade)),
                isBusy = reviewing.isBusy,
                busyDescription = chromeResource(R.string.review_waiting),
                onClick = { onIntent(ReviewIntent.GradeTapped(grade)) },
                modifier = Modifier.fillMaxWidth().ignoringADoubleTap(),
            )
        }
    }
}

@StringRes
private fun gradeLabelOf(grade: SentenceGrade): Int = when (grade) {
    SentenceGrade.Close -> R.string.review_grade_close
    SentenceGrade.Missed -> R.string.review_grade_missed
}
