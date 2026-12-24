package com.emm.mygame.feature.learning.reviews

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.emm.mygame.core.designsystem.art.MyGameIcon
import com.emm.mygame.core.designsystem.art.MyGameIcons
import com.emm.mygame.core.designsystem.control.MyGameErrorBanner
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameColors
import com.emm.mygame.core.designsystem.theme.MyGameRadii
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.ReviewRefusal
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.glossText
import com.emm.mygame.core.ui.rememberRevealOnce
import com.emm.mygame.feature.learning.R

internal const val RIGHT_ICON: String = "review_right_icon"

internal const val WRONG_ICON: String = "review_wrong_icon"

@Composable
internal fun ReviewStepLine(
    reviewing: ReviewUiState.Reviewing,
    onIntent: (ReviewIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (val step: ReviewUiState.ReviewStep = reviewing.step) {
        ReviewUiState.ReviewStep.Answering,
        ReviewUiState.ReviewStep.Checking,
        ReviewUiState.ReviewStep.Hinting,
        -> Unit
        ReviewUiState.ReviewStep.NearMiss -> NearMissLine(modifier = modifier)
        is ReviewUiState.ReviewStep.Refused ->
            RefusalLine(refusal = step.refusal, onIntent = onIntent, modifier = modifier.revealedOnce(step))
        ReviewUiState.ReviewStep.Unreachable ->
            MyGameInlineAlert(
                message = fixedCopyResource(R.string.review_unreachable),
                modifier = modifier.revealedOnce(step),
            )
        is ReviewUiState.ReviewStep.Correct -> CorrectLine(step = step, modifier = modifier)
        ReviewUiState.ReviewStep.Close -> CloseLine(modifier = modifier)
        is ReviewUiState.ReviewStep.Wrong ->
            WrongLine(card = reviewing.card, correct = step.correct, modifier = modifier)
    }
}

@Composable
internal fun Modifier.revealedOnce(step: ReviewUiState.ReviewStep): Modifier =
    bringIntoViewRequester(rememberRevealOnce(step))

@Composable
private fun RefusalLine(refusal: ReviewRefusal, onIntent: (ReviewIntent) -> Unit, modifier: Modifier = Modifier) {
    val message: String = fixedCopyResource(refusalLineOf(refusal))
    if (refusal.asksForAReread()) {
        MyGameErrorBanner(
            message = message,
            actionLabel = chromeResource(R.string.review_retry),
            onAction = { onIntent(ReviewIntent.RetryTapped) },
            modifier = modifier,
        )
    } else {
        MyGameInlineAlert(message = message, modifier = modifier)
    }
}

@Composable
private fun NearMissLine(modifier: Modifier = Modifier) {
    val colors: MyGameColors = MyGameTheme.colors
    val shape: RoundedCornerShape = RoundedCornerShape(MyGameRadii.md)
    MyGameText(
        text = fixedCopyResource(R.string.review_near_miss),
        style = MyGameTypography.body,
        color = colors.ink,
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceSunken, shape)
            .padding(horizontal = MyGameSpacing.step3, vertical = MyGameSpacing.step2)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun VerdictLine(icon: ImageVector, tag: String, text: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        modifier = modifier,
    ) {
        MyGameIcon(icon = icon, tint = MyGameTheme.colors.ink, modifier = Modifier.testTag(tag))
        MyGameText(text = text, style = MyGameTypography.title, color = MyGameTheme.colors.ink)
    }
}

@Composable
private fun CorrectLine(step: ReviewUiState.ReviewStep.Correct, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        VerdictLine(icon = MyGameIcons.check, tag = RIGHT_ICON, text = fixedCopyResource(R.string.review_correct))
        step.retainedLesson?.let { retained: ReviewUiState.RetainedLesson -> RetainedLessonLine(lesson = retained) }
    }
}

@Composable
private fun RetainedLessonLine(lesson: ReviewUiState.RetainedLesson, modifier: Modifier = Modifier) {
    MyGameText(
        text = withEnglishWords(retainedLessonLabelOf(lesson.number), lesson.words),
        style = MyGameTypography.body,
        color = MyGameTheme.colors.ink,
        modifier = modifier,
    )
}

@Composable
private fun retainedLessonLabelOf(number: Int?): String {
    if (number == null) return fixedCopyResource(R.string.review_this_lesson_retained)
    return fixedCopyResource(R.string.review_lesson_retained, "number" to number.toString())
}

@Composable
private fun CloseLine(modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        VerdictLine(icon = MyGameIcons.check, tag = RIGHT_ICON, text = fixedCopyResource(R.string.review_close))
        MyGameText(
            text = fixedCopyResource(R.string.review_close_returns),
            style = MyGameTypography.caption,
            color = MyGameTheme.colors.ink,
        )
    }
}

@Composable
private fun WrongLine(card: ReviewUiState.ReviewCard, correct: String, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        VerdictLine(icon = MyGameIcons.cross, tag = WRONG_ICON, text = fixedCopyResource(wrongLineOf(card)))
        card.shownAnswer?.let { answer: String ->
            MyGameText(
                text = withAnswer(fixedCopyResource(R.string.review_yours, "answer" to answer), card.spoken(answer)),
                style = MyGameTypography.body,
                color = MyGameTheme.colors.ink,
            )
        }
        MyGameText(
            text = withAnswer(
                line = fixedCopyResource(R.string.review_correct_form, "answer" to correct),
                answer = card.spoken(correct),
                weight = FontWeight.Bold,
            ),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.ink,
        )
        MyGameText(
            text = fixedCopyResource(R.string.review_returns),
            style = MyGameTypography.caption,
            color = MyGameTheme.colors.ink,
        )
    }
}

@StringRes
private fun wrongLineOf(card: ReviewUiState.ReviewCard): Int = when (card) {
    is ReviewUiState.ReviewCard.Recognition, is ReviewUiState.ReviewCard.Recall -> R.string.review_wrong
    is ReviewUiState.ReviewCard.Sentence -> R.string.review_missed
}

internal fun withEnglishWords(label: String, words: List<String>): AnnotatedString = buildAnnotatedString {
    append(label)
    append(" ")
    append(englishTextOf(words.joinToString(", ")))
}

@Composable
private fun ReviewUiState.ReviewCard.spoken(answer: String): AnnotatedString = when (this) {
    is ReviewUiState.ReviewCard.Recognition -> glossText(answer)
    is ReviewUiState.ReviewCard.Recall, is ReviewUiState.ReviewCard.Sentence -> AnnotatedString(answer)
}

private fun withAnswer(line: String, answer: AnnotatedString, weight: FontWeight? = null): AnnotatedString =
    buildAnnotatedString {
        val start: Int = line.lastIndexOf(answer.text)
        append(line.substring(0, start))
        withStyle(SpanStyle(fontWeight = weight)) { append(answer) }
        append(line.substring(start + answer.length))
    }

private fun ReviewRefusal.asksForAReread(): Boolean = when (this) {
    ReviewRefusal.ReviewNotDue,
    ReviewRefusal.UnknownChoice,
    ReviewRefusal.SentenceAwaitingGrade,
    ReviewRefusal.NoSentenceToGrade,
    ReviewRefusal.FrameNotShown,
    ReviewRefusal.WordNotHeld,
    ReviewRefusal.UnknownWord,
    -> true
    ReviewRefusal.HintOnRecognition, ReviewRefusal.Unrecognized -> false
}

@StringRes
private fun refusalLineOf(refusal: ReviewRefusal): Int = when (refusal) {
    ReviewRefusal.ReviewNotDue -> R.string.review_refusal_not_due
    ReviewRefusal.HintOnRecognition -> R.string.review_refusal_hint_on_recognition
    ReviewRefusal.UnknownChoice -> R.string.review_refusal_unknown_choice
    ReviewRefusal.SentenceAwaitingGrade -> R.string.review_refusal_sentence_awaiting_grade
    ReviewRefusal.NoSentenceToGrade -> R.string.review_refusal_no_sentence_to_grade
    ReviewRefusal.FrameNotShown -> R.string.review_refusal_frame_not_shown
    ReviewRefusal.WordNotHeld, ReviewRefusal.UnknownWord -> R.string.review_refusal_word_not_held
    ReviewRefusal.Unrecognized -> R.string.review_unreachable
}
