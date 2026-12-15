package com.emm.mygame.feature.learning.reviews.sentence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.SentenceComparison
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.voice.ListenButton
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.reviews.Cue
import com.emm.mygame.feature.learning.reviews.ReviewBlock
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.withEnglishWords

private val missedMark: SpanStyle =
    SpanStyle(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)

private val extraMark: SpanStyle = SpanStyle(textDecoration = TextDecoration.LineThrough)

@Composable
internal fun ColumnScope.SentenceCompared(
    card: ReviewUiState.ReviewCard.Sentence,
    comparison: SentenceComparison,
    reviewing: ReviewUiState.Reviewing,
    onIntent: (ReviewIntent) -> Unit,
) {
    ReviewBlock(reviewing = reviewing) {
        Cue(cue = card.gloss)
        MyGameText(
            text = fixedCopyResource(R.string.review_comparison_frame),
            style = MyGameTypography.label,
            color = MyGameTheme.colors.onBlock,
        )
        MyGameText(
            text = markedFrameOf(comparison),
            style = MyGameTypography.reading,
            color = MyGameTheme.colors.onBlock,
        )
    }
    ListenButton(
        canListen = card.listen.canListen,
        isSounding = card.listen.isSounding,
        busyDescription = chromeResource(R.string.review_waiting),
        onListen = { onIntent(ReviewIntent.ListenTapped) },
    )
    InkText(
        text = AnnotatedString(fixedCopyResource(R.string.review_comparison_title)),
        style = MyGameTypography.title,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    TypedSentence(comparison = comparison)
    Differences(comparison = comparison)
}

@Composable
private fun TypedSentence(comparison: SentenceComparison, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        MyGameText(
            text = fixedCopyResource(R.string.review_comparison_typed),
            style = MyGameTypography.label,
            color = MyGameTheme.colors.inkMuted,
        )
        InkText(text = markedTypedOf(comparison), style = MyGameTypography.reading)
    }
}

@Composable
private fun Differences(comparison: SentenceComparison, modifier: Modifier = Modifier) {
    val missed: List<String> =
        comparison.frame.filter(SentenceComparison.FrameSpan::isMissed).map(SentenceComparison.FrameSpan::text)
    val extra: List<String> =
        comparison.typed.filter(SentenceComparison.TypedSpan::isExtra).map(SentenceComparison.TypedSpan::text)
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1), modifier = modifier) {
        if (missed.isNotEmpty()) {
            InkText(
                text = withEnglishWords(fixedCopyResource(R.string.review_comparison_missed), missed),
                style = MyGameTypography.body,
            )
        }
        if (extra.isNotEmpty()) {
            InkText(
                text = withEnglishWords(fixedCopyResource(R.string.review_comparison_extra), extra),
                style = MyGameTypography.body,
            )
        }
    }
}

@Composable
private fun InkText(text: AnnotatedString, style: TextStyle, modifier: Modifier = Modifier) {
    MyGameText(text = text, style = style, color = MyGameTheme.colors.ink, modifier = modifier)
}

private fun markedFrameOf(comparison: SentenceComparison): AnnotatedString = buildAnnotatedString {
    comparison.frame.forEach { span: SentenceComparison.FrameSpan ->
        appendMarked(text = span.text, mark = missedMark.takeIf { span.isMissed })
    }
}

private fun markedTypedOf(comparison: SentenceComparison): AnnotatedString = buildAnnotatedString {
    comparison.typed.forEach { span: SentenceComparison.TypedSpan ->
        appendMarked(text = span.text, mark = extraMark.takeIf { span.isExtra })
    }
}

private fun AnnotatedString.Builder.appendMarked(text: String, mark: SpanStyle?) {
    withStyle(mark ?: SpanStyle()) { append(englishTextOf(text)) }
}
