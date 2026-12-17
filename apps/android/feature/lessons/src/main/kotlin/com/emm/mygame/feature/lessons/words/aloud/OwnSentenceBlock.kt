package com.emm.mygame.feature.lessons.words.aloud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.field.MyGameTextArea
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.OwnSentenceFault
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.projection.FinishClock
import com.emm.mygame.core.projection.finishClockOf
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.lessons.R
import com.emm.mygame.feature.lessons.words.LessonWordsIntent
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Instant

@Composable
internal fun OwnSentenceBlock(
    sentence: OwnSentence,
    onIntent: (LessonWordsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    val isSending: Boolean = sentence.check == OwnSentence.Check.Sending
    val focus: FocusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step3), modifier = modifier) {
        MyGameText(
            text = copy.fixedCopy(R.string.lessons_sentence_notice),
            style = MyGameTypography.caption,
            color = MyGameTheme.colors.inkMuted,
        )
        MyGameTextArea(
            value = sentence.text,
            label = fixedLabelOf(copy.fixedCopy(R.string.lessons_sentence_field)),
            isReadOnly = isSending,
            onValueChange = { text: String -> onIntent(LessonWordsIntent.OwnSentenceChanged(text)) },
        )
        MyGameOutlinedButton(
            label = fixedLabelOf(copy.fixedCopy(R.string.lessons_sentence_check)),
            isBusy = isSending,
            busyDescription = fixedLabelOf(copy.fixedCopy(R.string.lessons_sentence_checking)),
            onClick = {
                focus.clearFocus()
                onIntent(LessonWordsIntent.CheckSentenceTapped)
            },
        )
        (sentence.check as? OwnSentence.Check.Answered)?.let { answered: OwnSentence.Check.Answered ->
            SentenceAnswer(answered = answered, copy = copy)
        }
    }
}

@Composable
private fun SentenceAnswer(answered: OwnSentence.Check.Answered, copy: PlayerCopy, modifier: Modifier = Modifier) {
    val politely: Modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
    when (val result: SentenceFeedbackResult = answered.result) {
        SentenceFeedbackResult.Natural -> KindLine(copy.fixedCopy(R.string.lessons_sentence_natural), politely)
        is SentenceFeedbackResult.Corrected -> Column(
            verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1),
            modifier = politely,
        ) {
            KindLine(copy.fixedCopy(R.string.lessons_sentence_corrected))
            MyGameText(
                text = englishTextOf(result.correction),
                style = MyGameTypography.reading,
                color = MyGameTheme.colors.ink,
            )
        }
        SentenceFeedbackResult.Unclear -> KindLine(copy.fixedCopy(R.string.lessons_sentence_unclear), politely)
        SentenceFeedbackResult.Unavailable ->
            MyGameInlineAlert(message = copy.fixedCopy(R.string.lessons_sentence_unavailable), modifier = modifier)
        is SentenceFeedbackResult.BudgetSpent ->
            MyGameInlineAlert(message = copy.budgetSpentLineOf(result.nextAt, answered.answeredAt), modifier = modifier)
        is SentenceFeedbackResult.Refused -> MyGameInlineAlert(
            message = copy.fixedCopy(R.string.lessons_sentence_refusal, "fault" to faultKeyOf(result.fault)),
            modifier = modifier,
        )
    }
}

@Composable
private fun KindLine(line: String, modifier: Modifier = Modifier) {
    MyGameText(text = line, style = MyGameTypography.body, color = MyGameTheme.colors.ink, modifier = modifier)
}

private fun fixedLabelOf(line: String): MyGameLabel = MyGameLabel(text = line, translation = null)

private fun PlayerCopy.budgetSpentLineOf(nextAt: Instant, answeredAt: Instant?): String {
    val remaining: Duration? = answeredAt?.let { known: Instant -> nextAt - known }
    val opens: FinishClock = finishClockOf(nextAt, remaining ?: Duration.ZERO, ZoneId.systemDefault())
    return fixedCopy {
        text(
            R.string.lessons_sentence_budget_spent,
            "day" to if (remaining == null) "unknown" else dayKeyOf(opens.day),
            "hour" to hourKeyOf(opens.at),
            "time" to timeOf(opens.at),
        )
    }
}

private fun dayKeyOf(day: FinishClock.Day): String = when (day) {
    FinishClock.Day.Today -> "today"
    FinishClock.Day.Tomorrow -> "tomorrow"
    FinishClock.Day.Later -> "later"
}

private fun faultKeyOf(fault: OwnSentenceFault): String = when (fault) {
    OwnSentenceFault.Blank -> "blank"
    OwnSentenceFault.TooLong -> "tooLong"
    OwnSentenceFault.NoLetter -> "noLetter"
    OwnSentenceFault.NotLatin -> "notLatin"
}
