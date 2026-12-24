package com.emm.mygame.feature.learning.talk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.frame.MyGameSunkenCard
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.talk.TalkPlace
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.learning.R

@Composable
internal fun TalkPage(taking: TalkUiState.Taking, modifier: Modifier = Modifier) {
    val copy: TalkTaskCopy = copyOf(taking.task)
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameText(
            text = fixedCopyResource(copy.title),
            style = MyGameTypography.headline,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { heading() },
        )
        if (taking.isBeforeFirstTake) BodyLine(text = fixedCopyResource(copy.situation))
        when (taking.place) {
            TalkPlace.First -> {
                Questions(copy = copy, isTitled = taking.isBeforeFirstTake)
                OpeningLine(copy = copy)
                if (taking.isBeforeFirstTake) Help()
            }
            TalkPlace.Second -> {
                BodyLine(text = fixedCopyResource(R.string.talk_second))
                Questions(copy = copy, isTitled = false)
            }
            TalkPlace.Last -> BodyLine(text = fixedCopyResource(R.string.talk_third))
        }
    }
}

@Composable
private fun Questions(copy: TalkTaskCopy, isTitled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2)) {
        if (isTitled) LeadingLine(text = fixedCopyResource(R.string.talk_about))
        copy.questions.forEach { question: Int ->
            MyGameText(
                text = fixedCopyResource(question),
                style = MyGameTypography.gloss,
                color = MyGameTheme.colors.ink,
            )
        }
    }
}

@Composable
private fun OpeningLine(copy: TalkTaskCopy) {
    val opening: MyGameLabel = rememberPlayerCopy().englishWithMeaning(copy.opening)
    MyGameSunkenCard {
        LeadingLine(text = fixedCopyResource(R.string.talk_start_like))
        MyGameText(
            text = englishTextOf(opening.text),
            style = MyGameTypography.heading,
            color = MyGameTheme.colors.ink,
        )
        opening.translation?.let { meaning: String -> BodyLine(text = meaning) }
    }
}

@Composable
private fun Help() {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2)) {
        BodyLine(text = fixedCopyResource(R.string.talk_help_question))
        BodyLine(text = fixedCopyResource(R.string.talk_help_word))
        BodyLine(text = fixedCopyResource(R.string.talk_private))
    }
}

@Composable
private fun LeadingLine(text: String) {
    MyGameText(text = text, style = MyGameTypography.label, color = MyGameTheme.colors.inkMuted)
}

@Composable
private fun BodyLine(text: String) {
    MyGameText(text = text, style = MyGameTypography.body, color = MyGameTheme.colors.inkMuted)
}
